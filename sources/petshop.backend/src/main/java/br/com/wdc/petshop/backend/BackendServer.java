package br.com.wdc.petshop.backend;

import java.sql.SQLException;
import java.time.Duration;
import java.util.Arrays;

import javax.sql.DataSource;

import br.com.wdc.framework.api.security.CryptoProvider;
import br.com.wdc.framework.api.security.JceCryptoProvider;
import br.com.wdc.framework.api.server.ApiDispatcher;
import br.com.wdc.framework.api.server.ApiTasks;
import br.com.wdc.framework.api.server.javalin.JavalinApiRoutes;
import br.com.wdc.framework.auth.JwtSecretFile;
import br.com.wdc.framework.commons.concurrent.ScheduledExecutor;
import br.com.wdc.framework.commons.concurrent.ThreadScheduledExecutor;
import br.com.wdc.framework.commons.lang.Words;
import br.com.wdc.framework.commons.log.Log;
import br.com.wdc.framework.commons.log.Slf4jLogFactory;
import br.com.wdc.framework.commons.net.TrustedProxies;
import br.com.wdc.framework.commons.util.Defer;
import br.com.wdc.framework.domain.config.AppConfig;
import br.com.wdc.framework.domain.config.WorkDir;
import br.com.wdc.framework.domain.criteria.NormalizerDecomposer;
import br.com.wdc.petshop.api.impl.PetshopApiImpls;
import br.com.wdc.petshop.backend.supports.DataSourceSupport;
import br.com.wdc.petshop.backend.supports.JtaSupport;
import br.com.wdc.petshop.backend.web.Frontends;
import br.com.wdc.petshop.domain.PetshopConfig;
import br.com.wdc.petshop.persistence.PetshopRepositoryBootstrap;
import br.com.wdc.petshop.remote.PetshopRemoteHost;
import br.com.wdc.petshop.scripts.codegen.PetshopCodegen;
import br.com.wdc.petshop.scripts.database.DBCreate;
import br.com.wdc.petshop.scripts.database.DBRestore;

import io.javalin.Javalin;

/**
 * The pet shop's server: {@code [--workdir=<folder>] [port]}. The work directory comes from the argument or
 * {@value PetshopConfig#WORKDIR_ENV} ({@link PetshopConfig}); the port from {@code SERVER_PORT}, the argument or
 * {@code server.port}, in that order (8080 by default; 0 takes a free one).
 *
 * <p>
 * At the start it reads the configuration, makes sure of the JWT secret (the configured one, or the work directory's
 * own, {@code config/jwt.secret}), opens the connection pool, brings the schema up to date ({@link DBCreate}), binds
 * the repositories and the sign-in, hosts the remote views (the WebSocket and {@code /api/session/init}), and serves
 * the web builds of {@code deployment/}, the actions at {@code /api} (described at {@code /openapi.json}) and the
 * health checks ({@link Health}). A database out of reach at the start stops it: an orchestrator starts it again.
 * </p>
 */
public final class BackendServer {

    /** The port when neither the environment, the arguments nor the configuration give one. */
    public static final int DEFAULT_PORT = 8080;

    private static Log log = Log.getLogger(BackendServer.class);

    private final Defer cleanUp = new Defer();

    private Javalin app;

    private PetshopRemoteHost remoteHost;

    private BackendServer() {
    }

    /**
     * Starts a server on {@code port}, over the work directory already loaded into {@link PetshopConfig}
     * ({@link PetshopConfig.Internals#load}). What it opened is closed again when the start fails.
     */
    public static BackendServer start(int port) throws SQLException {
        var server = new BackendServer();
        var started = false;
        try {
            server.run(port);
            started = true;
            return server;
        } finally {
            // whatever stopped the start, what it opened is closed
            if (!started) {
                server.stop();
            }
        }
    }

    private void run(int port) throws SQLException {
        var config = PetshopConfig.getConfig();
        // SCRAM and the tokens run on the platform's cryptography
        CryptoProvider.BEAN.compareAndSet(null, new JceCryptoProvider());
        PetshopConfig.Internals.setJwtSecret(JwtSecretFile.ensure(config));

        // the background work: the sign-in's eviction, the remote sessions' flush and expiry (framework ADR 0110); the
        // bean only for the presenters' timers
        var scheduler = ThreadScheduledExecutor.ofVirtualThreads("background");
        this.cleanUp.push(scheduler::close);
        ScheduledExecutor.BEAN.set(scheduler);
        this.cleanUp.push(() -> ScheduledExecutor.BEAN.compareAndSet(scheduler, null));

        // the transactions' mode, before the pool, which enlists in JTA's when it is on (framework ADR 0009)
        JtaSupport.init(config, PetshopConfig.getDataDir(), this.cleanUp);
        DataSource dataSource = DataSourceSupport.open(config, this.cleanUp);
        try (var connection = dataSource.getConnection()) {
            new DBCreate().withConnection(connection)
                    .run();
        }

        PetshopRepositoryBootstrap.initialize(dataSource, this.cleanUp);
        PetshopRepositoryBootstrap.initializeSecurity(PetshopConfig.getJwtSecret(), DBCreate.AUTH_TABLES,
                Duration.ofDays(config.getInt("security.refresh.token.ttl.days", 7)), scheduler, this.cleanUp);
        var signInsPerMinute = config.getInt("security.auth.requestsPerMinute", 60);
        var registry = PetshopApiImpls.start(() -> signInsPerMinute, this.cleanUp);
        // an action that reports, asked with Prefer: respond-async, becomes a task the client follows
        var tasks = new ApiTasks(scheduler);
        this.cleanUp.push(tasks::close);
        var dispatcher = new ApiDispatcher(registry, tasks);
        var openApi = PetshopCodegen.openApiJson();
        var proxies = new TrustedProxies(config.getList("server.trustedProxies"));
        var remoteHost = PetshopRemoteHost.create(config, PetshopConfig.getJwtSecret(),
                PetshopConfig.getDeploymentDir(),
                proxies);
        var frontends = new Frontends(PetshopConfig.getDeploymentDir());

        var health = new Health(dataSource);
        this.app = Javalin.create(javalin -> {
            javalin.concurrency.useVirtualThreads = true;
            javalin.startup.showJavalinBanner = false;
            health.configure(javalin);
            // before the API: its session's start is under /api, and the API answers every path there
            remoteHost.configure(javalin);
            JavalinApiRoutes.configure(javalin, "", registry, dispatcher);
            JavalinApiRoutes.document(javalin, "/openapi.json", openApi);
            frontends.configure(javalin);
        });
        remoteHost.start(scheduler, this.cleanUp);
        this.remoteHost = remoteHost;
        this.cleanUp.push(this.app::stop);
        this.app.start(port);
        log.info("The pet shop server listens on port {}", this.app.port());
    }

    /** The remote host: the views' sessions. */
    public PetshopRemoteHost remoteHost() {
        return this.remoteHost;
    }

    /** The port the server listens on: the one asked for, or the one taken for 0. */
    public int port() {
        return this.app.port();
    }

    /** Stops the server and closes what it opened, last opened first. */
    public void stop() {
        this.cleanUp.run();
    }

    // the process's last word: a server that did not start, an error included, is logged before it exits (the
    // threads it opened would keep it alive)
    @SuppressWarnings("java:S1181")
    public static void main(String[] args) {
        WorkDir workDir;
        try {
            workDir = WorkDir.of(args, System.getenv(), PetshopConfig.WORKDIR_ENV);
        } catch (IllegalStateException e) {
            // no work folder, so no log yet: the command line's error output says why
            System.err.println(e.getMessage()); // NOSONAR java:S106
            System.exit(2);
            return;
        }
        LogBootstrap.initialize(workDir.dir());
        Log.setFactory(new Slf4jLogFactory());
        // the presentations fold text by the JDK's Normalizer, as the actions do (framework ADR 0129)
        Words.useDecomposer(NormalizerDecomposer.INSTANCE);
        log = Log.getLogger(BackendServer.class);

        var config = PetshopConfig.Internals.load(workDir);
        log.info("Work directory: {}", workDir);
        if (Arrays.asList(args)
                .contains(RESTORE_DATA_ARG)) {
            System.exit(restoreData(config) ? 0 : 1);
            return;
        }
        var port = config.getInt("server.port", DEFAULT_PORT);
        var rest = WorkDir.withoutArg(args);
        if (rest.length > 0) {
            port = parsePort(rest[0], port);
        }
        var portEnv = System.getenv("SERVER_PORT");
        if (portEnv != null && !portEnv.isBlank()) {
            port = parsePort(portEnv, port);
        }

        BackendServer server;
        try {
            server = start(port);
        } catch (Exception | Error failed) {
            log.error("The server did not start", failed);
            System.exit(1);
            return;
        }
        Runtime.getRuntime()
                .addShutdownHook(new Thread(server::stop, "petshop-shutdown"));
    }

    /** The argument that restores the demonstration's data instead of serving ({@link DBRestore}). */
    public static final String RESTORE_DATA_ARG = "--restore-data";

    /** Restores the database the configuration names to the demonstration's data; the server is not running. */
    // a command's last word: any failure, an error included, is logged before the process ends with its status
    @SuppressWarnings("java:S1181")
    static boolean restoreData(AppConfig config) {
        try (var opened = new Defer()) {
            DataSource dataSource = DataSourceSupport.open(config, opened);
            try (var connection = dataSource.getConnection()) {
                new DBRestore().withConnection(connection)
                        .run();
            }
            return true;
        } catch (Exception | Error failed) {
            log.error("The data was not restored", failed);
            return false;
        }
    }

    private static int parsePort(String text, int fallback) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException _) {
            log.warn("Not a port: {}; using {}", text, fallback);
            return fallback;
        }
    }
}

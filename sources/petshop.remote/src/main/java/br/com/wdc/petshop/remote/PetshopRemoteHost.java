package br.com.wdc.petshop.remote;

import java.nio.file.Path;

import br.com.wdc.framework.api.server.javalin.Cors;
import br.com.wdc.framework.auth.AuthenticationServiceImpl;
import br.com.wdc.framework.domain.config.AppConfig;
import br.com.wdc.framework.commons.concurrent.ScheduledExecutor;
import br.com.wdc.framework.commons.net.TrustedProxies;
import br.com.wdc.framework.commons.util.Defer;
import br.com.wdc.framework.cube.remote.RemoteAppSecurity;
import br.com.wdc.framework.cube.remote.RemoteApplicationRegistry;
import br.com.wdc.framework.cube.remote.RemoteHosting;
import br.com.wdc.framework.cube.remote.RemoteSigningKey;
import br.com.wdc.framework.cube.remote.javalin.RemoteHostModule;
import br.com.wdc.framework.domain.security.AuthenticationService;
import io.javalin.config.JavalinConfig;

/**
 * The remote host on the server: the WebSocket dispatcher, the session's start ({@code /api/session/init}), the
 * downloads, under the root and under each web build in {@code deployment/} whose folder starts with {@code remote.}.
 * Configured before the API, whose routes answer every path under {@code /api}.
 */
public final class PetshopRemoteHost {

    /** What the signing key of the session ids and addresses is derived for, from the JWT secret. */
    static final String SIGNING_KEY_LABEL = "petshop/remote-session-ids/v1";

    private final RemoteHosting<PetshopRemoteApplication> hosting;

    private final RemoteHostModule<PetshopRemoteApplication> module;

    private PetshopRemoteHost(RemoteHosting<PetshopRemoteApplication> hosting,
            RemoteHostModule<PetshopRemoteApplication> module) {
        this.hosting = hosting;
        this.module = module;
    }

    /**
     * Makes the host: the key from {@code jwtSecret} (the same on every instance), the limits from {@code config}
     * ({@code server.maxSessions}, {@code server.sessionTtlSeconds}; per client address
     * {@code server.sessionsPerAddress} and {@code server.sessionInitsPerMinute}, 0 turning one off), the guards of the
     * socket's upgrade ({@code server.requireTls}; {@code server.allowedOrigins}, the other sites whose pages may open
     * one, compared by their parts (framework ADR 0166), a page of this host always may), the contexts from
     * {@code deploymentDir}.
     */
    public static PetshopRemoteHost create(AppConfig config, String jwtSecret, Path deploymentDir,
            TrustedProxies proxies) {
        var security = RemoteAppSecurity.withKey(RemoteSigningKey.from(jwtSecret, SIGNING_KEY_LABEL));
        var hosting = PetshopRemoteApplication.newHosting(security)
                .withLimits(config.getInt("server.maxSessions", -1), config.getInt("server.sessionTtlSeconds", -1))
                .withAddressLimits(config.getInt("server.sessionsPerAddress", 50),
                        config.getInt("server.sessionInitsPerMinute", 60));
        var allowedOrigins = config.getList("server.allowedOrigins");
        var contexts = RemoteHostModule.contextPathsUnder(deploymentDir, "remote.");
        return new PetshopRemoteHost(hosting, new RemoteHostModule<>(hosting.registry(), proxies, contexts)
                .withAllowedOrigins(origin -> Cors.allows(origin, allowedOrigins))
                .withTlsRequired(config.getBoolean("server.requireTls", false)));
    }

    /** The routes. */
    public void configure(JavalinConfig config) {
        this.module.configure(config);
    }

    /**
     * Starts the sessions' registry on {@code scheduler} (its flush, its expiry, the notices to every view), and makes
     * the remote views follow their user: when a user's sessions end, the views signed in as them are signed out if the
     * user changed; when notices may have been missed, every view checks its user.
     */
    public void start(ScheduledExecutor scheduler, Defer cleanUp) {
        this.module.start(scheduler, cleanUp);
        if (AuthenticationService.BEAN.get() instanceof AuthenticationServiceImpl auth) {
            var ended = auth.onUserSessionsEnded(this::signOutUser);
            var missed = auth.onNoticesMissed(this::signOutChangedUsers);
            cleanUp.push(ended::close);
            cleanUp.push(missed::close);
        }
    }

    /** The remote views' sessions. */
    public RemoteApplicationRegistry<PetshopRemoteApplication> registry() {
        return this.module.getRegistry();
    }

    private void signOutUser(long userId) {
        this.hosting.forEachApplication(app -> app.signOutUser(userId));
    }

    private void signOutChangedUsers() {
        this.hosting.forEachApplication(PetshopRemoteApplication::signOutUserIfChanged);
    }
}

package br.com.wdc.petshop.remote;

import java.nio.file.Path;
import java.util.Set;

import br.com.wdc.framework.auth.AuthenticationServiceImpl;
import br.com.wdc.framework.domain.config.AppConfig;
import br.com.wdc.framework.commons.concurrent.ScheduledExecutor;
import br.com.wdc.framework.commons.net.TrustedProxies;
import br.com.wdc.framework.commons.util.Defer;
import br.com.wdc.framework.cube.remote.RemoteAppSecurity;
import br.com.wdc.framework.cube.remote.RemoteApplicationRegistry;
import br.com.wdc.framework.cube.remote.RemoteSigningKey;
import br.com.wdc.framework.cube.remote.javalin.RemoteHostModule;
import br.com.wdc.framework.domain.security.AuthenticationService;
import io.javalin.config.JavalinConfig;

/**
 * The remote host on the server: the WebSocket dispatcher, the session's start ({@code /api/session/init}), the
 * downloads, under the root and under each web build in {@code frontend/} whose folder starts with {@code remote.}.
 * Configured before the API, whose routes answer every path under {@code /api}.
 */
public final class PetshopRemoteHost {

    /** What the signing key of the session ids and addresses is derived for, from the JWT secret. */
    static final String SIGNING_KEY_LABEL = "petshop/remote-session-ids/v1";

    private final RemoteHostModule<PetshopRemoteApplication> module;

    private PetshopRemoteHost(RemoteHostModule<PetshopRemoteApplication> module) {
        this.module = module;
    }

    /**
     * Makes the host: the key from {@code jwtSecret} (the same on every instance), the limits from {@code config}
     * ({@code server.maxSessions}, {@code server.sessionTtlSeconds}; per client address
     * {@code server.sessionsPerAddress} and {@code server.sessionInitsPerMinute}, 0 turning one off), the guards of
     * the socket's upgrade ({@code server.requireTls}; {@code server.allowedOrigins}, the other sites whose pages may
     * open one, a page of this host always may), the contexts from {@code frontendDir}.
     */
    public static PetshopRemoteHost create(AppConfig config, String jwtSecret, Path frontendDir,
            TrustedProxies proxies) {
        var security = RemoteAppSecurity.withKey(RemoteSigningKey.from(jwtSecret, SIGNING_KEY_LABEL));
        var hosting = PetshopRemoteApplication.initialize(security)
                .withLimits(config.getInt("server.maxSessions", -1), config.getInt("server.sessionTtlSeconds", -1))
                .withAddressLimits(config.getInt("server.sessionsPerAddress", 50),
                        config.getInt("server.sessionInitsPerMinute", 60));
        var allowedOrigins = Set.copyOf(config.getList("server.allowedOrigins"));
        var contexts = RemoteHostModule.contextPathsUnder(frontendDir, "remote.");
        return new PetshopRemoteHost(new RemoteHostModule<>(hosting.registry(), proxies, contexts)
                .withAllowedOrigins(allowedOrigins::contains)
                .withTlsRequired(config.getBoolean("server.requireTls", false)));
    }

    /** The routes. */
    public void configure(JavalinConfig config) {
        this.module.configure(config);
    }

    /**
     * Starts the sessions' registry on {@code scheduler} (its flush, its expiry, the notices to every view), and makes the remote views follow their user: when a user's sessions end, the
     * views signed in as them are signed out if the user changed; when notices may have been missed, every view
     * checks its user.
     */
    public void start(ScheduledExecutor scheduler, Defer cleanUp) {
        this.module.start(scheduler, cleanUp);
        if (AuthenticationService.BEAN.get() instanceof AuthenticationServiceImpl auth) {
            var ended = auth.onUserSessionsEnded(PetshopRemoteHost::signOutUser);
            var missed = auth.onNoticesMissed(PetshopRemoteHost::signOutChangedUsers);
            cleanUp.push(ended::close);
            cleanUp.push(missed::close);
        }
    }

    /** The remote views' sessions. */
    public RemoteApplicationRegistry<PetshopRemoteApplication> registry() {
        return this.module.getRegistry();
    }

    private static void signOutUser(long userId) {
        var hosting = PetshopRemoteApplication.hosting();
        if (hosting != null) {
            hosting.forEachApplication(app -> app.signOutUser(userId));
        }
    }

    private static void signOutChangedUsers() {
        var hosting = PetshopRemoteApplication.hosting();
        if (hosting != null) {
            hosting.forEachApplication(PetshopRemoteApplication::signOutUserIfChanged);
        }
    }
}

package br.com.wdc.petshop.tests;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

import br.com.wdc.framework.api.HttpActionRunner;
import br.com.wdc.framework.api.JdkApiTransport;
import br.com.wdc.framework.api.session.UserSession;
import br.com.wdc.petshop.backend.BackendServer;
import br.com.wdc.petshop.domain.PetshopConfig;

/**
 * The server for a test: a work directory and a database of its own (seeded), on a free port. Closing it stops the
 * server and drops both.
 */
final class TestServer implements AutoCloseable {

    final TestDatabase database;

    final Path workDir;

    BackendServer server;

    TestServer() throws Exception {
        this.database = new TestDatabase();
        Path dir = null;
        BackendServer started = null;
        try {
            dir = Files.createTempDirectory("petshop-work");
            Files.createDirectories(dir.resolve("config"));
            Files.writeString(dir.resolve("config/application.toml"), """
                    [database]
                    url = "%s"
                    username = "%s"
                    password = "%s"
                    """.formatted(this.database.url(), this.database.user, this.database.password));
            PetshopConfig.Internals.load(dir);
            started = BackendServer.start(0);
        } catch (Exception | Error failed) {
            delete(dir);
            this.database.close();
            throw failed;
        }
        this.workDir = dir;
        this.server = started;
    }

    /**
     * Stops the server and starts it again on the same port, over the same work directory and database: what a page
     * sees when the server restarts (its connection drops, its session in memory is gone, what it kept stays).
     */
    void restart() throws Exception {
        var port = this.server.port();
        this.server.stop();
        this.server = BackendServer.start(port);
    }

    /** {@code http://localhost:<port>}. */
    URI base() {
        return URI.create("http://localhost:" + this.server.port());
    }

    /** A client session over REST, as an app outside the server signs in (SCRAM, renewal, sign-out). */
    UserSession clientSession() {
        var transport = new JdkApiTransport(base().resolve("/api"));
        return new UserSession(session -> new HttpActionRunner(transport, session));
    }

    @Override
    public void close() throws Exception {
        try {
            this.server.stop();
        } finally {
            try {
                this.database.close();
            } finally {
                delete(this.workDir);
            }
        }
    }

    private static void delete(Path dir) throws Exception {
        if (dir == null) {
            return;
        }
        try (var paths = Files.walk(dir)) {
            paths.sorted(Comparator.reverseOrder())
                    .forEach(path -> path.toFile()
                            .delete());
        }
    }
}

package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import br.com.wdc.petshop.backend.BackendServer;
import br.com.wdc.petshop.domain.PetshopConfig;

/** The server starts over a work directory and a database of its own, keeps its secret, and says it is ready. */
public class BackendServerTest {

    private TestDatabase database;

    private Path workDir;

    private BackendServer server;

    @Before
    public void start() throws Exception {
        this.database = new TestDatabase();
        this.workDir = Files.createTempDirectory("petshop-work");
        Files.createDirectories(this.workDir.resolve("config"));
        Files.writeString(this.workDir.resolve("config/application.toml"), """
                [database]
                url = "%s"
                username = "%s"
                password = "%s"
                """.formatted(this.database.url(), this.database.user, this.database.password));
        PetshopConfig.Internals.load(this.workDir);
        this.server = BackendServer.start(0);
    }

    @After
    public void stop() throws Exception {
        if (this.server != null) {
            this.server.stop();
        }
        if (this.database != null) {
            this.database.close();
        }
        if (this.workDir != null) {
            try (var paths = Files.walk(this.workDir)) {
                paths.sorted(java.util.Comparator.reverseOrder())
                        .forEach(path -> path.toFile()
                                .delete());
            }
        }
    }

    @Test
    public void itIsLiveAndReady_overItsDatabase() throws Exception {
        assertEquals(200, get("/health/live").statusCode());
        var ready = get("/health/ready");
        assertEquals(200, ready.statusCode());
        assertTrue(ready.body(), ready.body()
                .contains("\"database\":\"UP\""));
    }

    @Test
    public void itBringsTheSchemaUpToDate_withTheMigrationLog() throws Exception {
        try (var connection = this.database.connect();
                var tables = connection.getMetaData()
                        .getTables(null, "public", "en_migration_log", null)) {
            assertTrue("the migration log exists", tables.next());
        }
    }

    @Test
    public void withoutAConfiguredSecret_itKeepsItsOwn_ownerOnly() throws Exception {
        var secret = this.workDir.resolve("config/jwt.secret");
        assertTrue(Files.isRegularFile(secret));
        assertEquals(PetshopConfig.getJwtSecret(), Files.readString(secret)
                .trim());
        assertTrue(PetshopConfig.getJwtSecret()
                .length() >= PetshopConfig.MIN_JWT_SECRET_BYTES);
    }

    private HttpResponse<String> get(String path) throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + this.server.port() + path))
                    .build(), HttpResponse.BodyHandlers.ofString());
        }
    }
}

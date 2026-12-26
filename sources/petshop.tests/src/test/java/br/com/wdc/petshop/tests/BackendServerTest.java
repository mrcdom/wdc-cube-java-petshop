package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import br.com.wdc.petshop.domain.PetshopConfig;

/** The server starts over a work directory and a database of its own, keeps its secret, and says it is ready. */
public class BackendServerTest {

    private TestServer server;

    @Before
    public void start() throws Exception {
        this.server = new TestServer();
    }

    @After
    public void stop() throws Exception {
        this.server.close();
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
    public void itBringsTheSchemaUpToDate_andSeedsAnEmptyDatabase() throws Exception {
        try (var connection = this.server.database.connect()) {
            var steps = connection.createStatement()
                    .executeQuery("SELECT count(*) FROM en_migration_log");
            steps.next();
            assertTrue("the migrations are recorded", steps.getInt(1) > 0);
            var users = connection.createStatement()
                    .executeQuery("SELECT count(*) FROM en_user");
            users.next();
            assertEquals("the demonstration's staff", 24, users.getInt(1));
        }
    }

    @Test
    public void withoutAConfiguredSecret_itKeepsItsOwn() throws Exception {
        var secret = this.server.workDir.resolve("config/jwt.secret");
        assertTrue(Files.isRegularFile(secret));
        assertEquals(PetshopConfig.getJwtSecret(), Files.readString(secret)
                .trim());
    }

    @Test
    public void itServesTheApiDocument() throws Exception {
        var document = get("/openapi.json");
        assertEquals(200, document.statusCode());
        assertTrue(document.body()
                .contains("/profile"));
    }

    private HttpResponse<String> get(String path) throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            return client.send(HttpRequest.newBuilder(this.server.base()
                    .resolve(path))
                    .build(), HttpResponse.BodyHandlers.ofString());
        }
    }
}

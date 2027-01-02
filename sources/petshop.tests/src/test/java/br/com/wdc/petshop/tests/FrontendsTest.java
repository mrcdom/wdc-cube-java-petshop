package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import br.com.wdc.petshop.backend.web.Frontends;
import io.javalin.Javalin;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** The web builds of {@code deployment/}, each at its folder's path: their files, and never a hidden one. */
public class FrontendsTest {

    @Rule
    public final TemporaryFolder deployment = new TemporaryFolder();

    private Path folder;

    private Javalin server;

    private HttpClient client;

    @Before
    public void start() throws Exception {
        this.folder = Files.createDirectory(this.deployment.getRoot()
                .toPath()
                .resolve(Frontends.DEFAULT));
        write("index.html", "the page");
        // the real path: the static files refuse one reached through a link (the temporary folder, on macOS)
        var frontends = new Frontends(this.deployment.getRoot()
                .toPath()
                .toRealPath());
        this.server = Javalin.create(config -> {
            config.startup.showJavalinBanner = false;
            frontends.configure(config);
        })
                .start(0);
        this.client = HttpClient.newHttpClient();
    }

    @After
    public void stop() {
        this.client.close();
        this.server.stop();
    }

    @Test
    public void aBuildsFiles_areServed_andTheRootGoesToThePage() throws Exception {
        write("assets/pets-B.1_x.js", "a script");
        write("maps/a b.json", "a map");
        assertEquals("the page", get("/remote.web/").body());
        assertEquals("the page", get("/remote.web/index.html").body());
        assertEquals("a script", get("/remote.web/assets/pets-B.1_x.js").body());
        assertEquals("a map", get("/remote.web/maps/a%20b.json").body());
        assertEquals(404, get("/remote.web/none.js").statusCode());

        var root = get("/");
        assertEquals(302, root.statusCode());
        assertEquals("/remote.web/", root.headers()
                .firstValue("Location")
                .orElse(null));
    }

    @Test
    public void aHiddenFile_leftInTheFolder_isNotServed() throws Exception {
        var hidden = List.of(".env", ".keys.json", ".git/config", ".git/settings.json", "assets/.env",
                "assets/.git/data.json");
        for (var name : hidden) {
            write(name, "a secret");
            assertEquals(name, 404, get("/remote.web/" + name).statusCode());
        }
        for (var written : List.of("/remote.web/%2Eenv", "/remote.web/%2egit/settings.json",
                "/remote.web/assets/%2Eenv", "/remote.web/.env;a=b")) {
            assertEquals(written, 404, get(written).statusCode());
        }
        // another way to write the path opens no other way to them
        for (var written : List.of("//remote.web/.env", "/remote.web//.env", "/%72emote.web/.env",
                "/remote.web;a=b/.env", "/remote.web/./.env", "/remote.web/assets/../.env", "/remote.web/assets%2F.env",
                "/remote.web/assets%5C.env", "/remote.web/%252Eenv", "/remote.web/%.env")) {
            assertNotEquals(written, 200, status(written));
        }
    }

    private void write(String name, String content) throws Exception {
        var file = this.folder.resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

    private HttpResponse<String> get(String path) throws Exception {
        return this.client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + this.server.port() + path))
                .build(), HttpResponse.BodyHandlers.ofString());
    }

    /** The status of {@code path} sent as it is written, which a {@link URI} may refuse to hold. */
    private int status(String path) throws Exception {
        try (var socket = new Socket("localhost", this.server.port())) {
            socket.getOutputStream()
                    .write(("GET " + path + " HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n").getBytes(
                            StandardCharsets.US_ASCII));
            var answer = new String(socket.getInputStream()
                    .readAllBytes(), StandardCharsets.UTF_8);
            return Integer.parseInt(answer.split(" ")[1]);
        }
    }
}

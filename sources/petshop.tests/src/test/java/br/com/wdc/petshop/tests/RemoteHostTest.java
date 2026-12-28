package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.regex.Pattern;

import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import br.com.wdc.framework.commons.security.ChannelCrypto;
import br.com.wdc.framework.cube.remote.RemoteAppSecurity;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import br.com.wdc.petshop.remote.PetshopRemoteApplication;

/**
 * The server's composition, the one test over the WebSocket: a page reaches the presentation (the remote host is
 * configured before the API, started on its scheduler, signs and follows addresses). What the transport does is the
 * framework's, tested by its conformance fixtures; the rules are the presenters', tested on the test host
 * ({@link ShellTest}); what a view draws of a scope is the views' own tests'.
 */
public class RemoteHostTest {

    /** The browser's own view (framework {@code RemoteBrowserPresenter}). */
    private static final String BROWSER = "7b32e816a191:0";

    private static TestServer server;

    private static final HttpClient HTTP = HttpClient.newHttpClient();

    @BeforeClass
    public static void start() throws Exception {
        server = new TestServer();
    }

    @AfterClass
    public static void stop() throws Exception {
        server.close();
    }

    @Test
    public void aPageWithoutASession_opensAtTheSignIn_carryingWhereItWasGoing() throws Exception {
        var init = HTTP.send(HttpRequest.newBuilder(server.base()
                .resolve("/api/session/init"))
                .build(), HttpResponse.BodyHandlers.ofString());
        var appId = field(init.body(), "appId");
        assertNotNull(init.body(), appId);

        var tab = new Socket();
        tab.ws = HTTP.newWebSocketBuilder()
                .buildAsync(URI.create(server.base()
                        .toString()
                        .replaceFirst("^http", "ws") + "/dispatcher/" + RemoteAppSecurity.routeOf(appId)), tab)
                .join();
        try {
            var own = ChannelCrypto.newKeyPair();
            tab.send("{\"requestId\":-1,\"protocol\":3,\"appId\":\"" + appId + "\",\"clientKey\":\""
                    + ChannelCrypto.encodePublicKey(own.getPublic()) + "\"}");
            assertNotNull("the handshake is answered", tab.next(m -> m.contains("\"serverKey\"")));

            // an address the page had (the host signed it): a bookmark, a reload
            var security = PetshopRemoteApplication.hosting()
                    .registry()
                    .getSecurity();
            var address = "pets?lj-unit=2&sign=" + security.signAddress("pets?lj-unit=2");
            tab.send("{\"requestId\":0,\"event\":[\"" + BROWSER + ":-1\"],\"" + BROWSER
                    + "\":{\"p.path\":\"" + address + "\"}}");
            var answer = tab.next(m -> m.contains("\"requestId\":0"));
            assertNotNull("the page's start is answered", answer);
            assertTrue(answer, answer.contains("\"uri\":\"sign-in?en-next=pets%3Flj-unit%3D2&sign="));
            assertTrue("the sign-in is drawn: " + answer, answer.contains("\"" + SignInScope.CLASS_ID + ":"));
        } finally {
            tab.ws.sendClose(WebSocket.NORMAL_CLOSURE, "")
                    .join();
        }
    }

    private static String field(String json, String name) {
        var matcher = Pattern.compile("\"" + name + "\"\\s*:\\s*\"([^\"]+)\"")
                .matcher(json);
        return matcher.find() ? matcher.group(1) : null;
    }

    /** A page's connection: what it receives, in order. */
    private static final class Socket implements WebSocket.Listener {

        WebSocket ws;

        final LinkedBlockingQueue<String> messages = new LinkedBlockingQueue<>();

        private final List<CharSequence> parts = new ArrayList<>();

        void send(String json) {
            this.ws.sendText(json, true)
                    .join();
        }

        String next(Predicate<String> wanted) throws InterruptedException {
            var until = System.currentTimeMillis() + 5_000;
            while (System.currentTimeMillis() < until) {
                var message = this.messages.poll(100, TimeUnit.MILLISECONDS);
                if (message != null && wanted.test(message)) {
                    return message;
                }
            }
            return null;
        }

        @Override
        public CompletionStage<?> onText(WebSocket socket, CharSequence data, boolean last) {
            this.parts.add(data);
            if (last) {
                this.messages.add(String.join("", this.parts));
                this.parts.clear();
            }
            socket.request(1);
            return null;
        }
    }
}

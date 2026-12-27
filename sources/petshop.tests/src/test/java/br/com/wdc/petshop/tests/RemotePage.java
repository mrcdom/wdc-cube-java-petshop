package br.com.wdc.petshop.tests;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.cube.remote.bridge.java.HostClient;
import br.com.wdc.framework.cube.remote.bridge.java.model.ScopeSnapshot;
import br.com.wdc.framework.commons.storage.ClientStorage;
import br.com.wdc.petshop.presentation.presenter.RootScope;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedScope;
import br.com.wdc.petshop.presentation.presenter.restricted.SectionScope;

/**
 * A page of the pet shop as a browser drives it, over the real protocol (framework {@code HostClient}): what it draws
 * is the chain of views from the browser's own (its {@code contentViewId}) down, read by the scopes' class ids; what it
 * does is the events of those views.
 */
final class RemotePage implements AutoCloseable {

    static final Duration WAIT = Duration.ofSeconds(10);

    final HostClient client;

    private RemotePage(HostClient client) {
        this.client = client;
    }

    /** Opens the page at {@code path} (an address the host signed, or {@code null} for the start). */
    static RemotePage open(String serverUrl, String path, ClientStorage persistent) throws Exception {
        var options = new HostClient.Options(serverUrl).withPath(path)
                .withReconnectDelay(Duration.ofMillis(200), Duration.ofSeconds(1));
        if (persistent != null) {
            options.withPersistentStorage(persistent);
        }
        var client = HostClient.open(options);
        var page = new RemotePage(client);
        page.until("the first screen", () -> page.content() != null);
        return page;
    }

    /** The address the page is at (the fragment, signed). */
    String address() {
        return this.client.uri();
    }

    /** The place in the address: {@code pets} of {@code pets?lj-unit=2&sign=...}. */
    String place() {
        var uri = address();
        return uri == null ? null : uri.split("\\?")[0];
    }

    /** What the page's body draws: the sign-in, the recovery or the store's shell. */
    ScopeSnapshot content() {
        var root = child(this.client.scope(HostClient.BROWSER_VSID), "contentViewId");
        if (root == null || !root.instanceId()
                .startsWith(RootScope.CLASS_ID + ":")) {
            return null;
        }
        return child(root, "contentViewId");
    }

    ScopeSnapshot signIn() {
        return of(content(), SignInScope.CLASS_ID);
    }

    ScopeSnapshot shell() {
        return of(content(), RestrictedScope.CLASS_ID);
    }

    /** The section's screen, in the shell's body. */
    ScopeSnapshot section() {
        return of(child(shell(), "contentViewId"), SectionScope.CLASS_ID);
    }

    /** The menu's items, in order. */
    List<ScopeSnapshot> menu() {
        var shell = shell();
        if (shell == null || !(shell.values()
                .get("menuViewIds") instanceof List<?> ids)) {
            return List.of();
        }
        return ids.stream()
                .map(id -> this.client.scope(String.valueOf(id)))
                .filter(Objects::nonNull)
                .toList();
    }

    /** The sections in the menu, by id. */
    List<String> sections() {
        return menu().stream()
                .map(item -> item.getString("icon"))
                .toList();
    }

    /** The browser's own scope: the connection's state ({@code error} while reconnecting). */
    ScopeSnapshot browser() {
        return this.client.scope(HostClient.BROWSER_VSID);
    }

    /** Signs in through the sign-in's event, the password ciphered as the browser sends it. */
    void signIn(String login, String password) throws Exception {
        var signIn = Objects.requireNonNull(signIn(), "the sign-in is not on screen");
        this.client.awaitResponseFor(this.client.submit(signIn.instanceId(), 1,
                Map.of("p.login", login, "p.password", HostClient.secret(password))), WAIT);
    }

    /** Opens a section through its menu item. */
    void select(String section) throws Exception {
        var item = menu().stream()
                .filter(candidate -> section.equals(candidate.getString("icon")))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no " + section + " in the menu: " + sections()));
        this.client.awaitResponseFor(this.client.submit(item.instanceId(), 1, Map.of()), WAIT);
    }

    void signOut() throws Exception {
        this.client.awaitResponseFor(this.client.submit(shell().instanceId(), 2, Map.of()), WAIT);
    }

    void until(String what, java.util.function.BooleanSupplier condition) throws Exception {
        try {
            this.client.awaitUntil(condition, WAIT);
        } catch (java.util.concurrent.TimeoutException timedOut) {
            throw new AssertionError("timed out waiting for " + what + " at " + address(), timedOut);
        }
    }

    private ScopeSnapshot child(ScopeSnapshot parent, String field) {
        if (parent == null) {
            return null;
        }
        var vsid = parent.getString(field);
        return vsid == null ? null : this.client.scope(vsid);
    }

    private static ScopeSnapshot of(ScopeSnapshot scope, String classId) {
        return scope != null && scope.instanceId()
                .startsWith(classId + ":") ? scope : null;
    }

    @Override
    public void close() {
        this.client.close();
    }
}

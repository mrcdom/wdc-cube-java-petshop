package br.com.wdc.petshop.presentation.presenter.account.signin;

import java.util.List;

import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.session.SessionStructs;
import br.com.wdc.framework.api.session.SessionStructs.SignedIn;
import br.com.wdc.framework.commons.lang.Spaces;
import br.com.wdc.framework.commons.log.Log;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.api.user.UserStructs;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.account.forgot.ForgotPasswordKeys;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope.DemoUser;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;

/**
 * The sign-in: SCRAM through the application's session (framework ADR 0105), then the address the store's guard refused
 * ({@code next}), or the store's first screen. The credentials are right but that screen does not open: the sign-in is
 * undone, and the sign-in says so.
 */
public class SignInPresenter extends AbstractCubePresenter<PetshopApplication, SignInScope> {

    private static final Log LOG = Log.getLogger(SignInPresenter.class);

    /** One user of each profile, as the TypeScript pet shop's sign-in lists them. */
    static final List<DemoUser> DEMO_USERS = List.of(
            new DemoUser("ana", Profile.MANAGER),
            new DemoUser("bruno", Profile.RECEPTIONIST),
            new DemoUser("carla", Profile.VETERINARIAN),
            new DemoUser("davi", Profile.GROOMER),
            new DemoUser("elisa", Profile.CASHIER));

    /**
     * Where to go once signed in: read from the address on every navigation (a reused presenter never keeps an earlier
     * attempt's), and published back, so a reload keeps it.
     */
    private final Prop<String> next = state("next");

    public SignInPresenter(PetshopApplication app) {
        super(app, new SignInScope());
        this.scope.demoPassword.set(UserStructs.DEMO_PASSWORD);
        this.scope.demoUsers.set(DEMO_USERS);
        this.scope.onSignIn.bind(this::onSignIn);
        this.scope.onForgot.bind(this::onForgot);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new SignInKeys(this.app, intent);
        this.next.set(keys.next());
        keys.showInParent(this.scope);
        if (keys.sessionExpired()) {
            this.scope.error.set(9, Messages.errorSigninSessionEnded());
        }
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new SignInKeys(this.app, intent).withNext(this.next.get());
    }

    private void onSignIn(String login, String password) {
        this.scope.login.set(login == null ? "" : login.trim());
        this.scope.error.clear();
        if (Spaces.isBlank(login) || password == null || password.isEmpty()) {
            // no login is no user: refused here, as one not recognized, without asking the server
            this.scope.error.set(1, Messages.errorSigninUnrecognized());
            return;
        }
        this.scope.busy.set(true);
        SignedIn signedIn;
        try {
            signedIn = this.app.getSession()
                    .signIn(login.trim(), password);
        } catch (ApiException refused) {
            this.scope.busy.set(false);
            showRefusal(refused);
            return;
        } catch (RuntimeException unreachable) {
            this.scope.busy.set(false);
            if (this.app.getSession()
                    .isClosed()) {
                return; // the application ended while the sign-in was on its way
            }
            this.scope.error.set(5, Messages.errorConnection());
            LOG.error("The sign-in did not reach the server", unreachable);
            return;
        }

        this.app.startSession(signedIn.user(), signedIn.persistentToken());
        openFirstScreen();
    }

    /** Why the server refused the sign-in: not recognized, too many tries, the database off, or no answer. */
    private void showRefusal(ApiException refused) {
        if (refused.is(SessionStructs.Error.INVALID_CREDENTIALS)) {
            this.scope.error.set(1, Messages.errorSigninUnrecognized());
        } else if (refused.is(Api.Error.TOO_MANY_REQUESTS)) {
            var seconds = secondsOf(refused);
            this.scope.error.set(7, seconds != null ? Messages.errorSigninTooManySeconds(seconds)
                    : Messages.errorSigninTooMany());
        } else if (refused.is(Api.Error.UNAVAILABLE)) {
            this.scope.error.set(4, Messages.errorDatabaseOffline());
        } else {
            this.scope.error.set(5, Messages.errorConnection());
            LOG.error("The sign-in did not reach the server", refused);
        }
    }

    /** The screen the sign-in was asked from, else the store; the sign-in undone when it does not open. */
    private void openFirstScreen() {
        try {
            // the fields wait (busy) until the first screen opened, or the sign-in was undone; the sign-in leaves no
            // entry in the history: Back from the store does not come back to it
            var opened = this.next.get();
            if (opened != null) {
                this.app.replaceHistoryEntry();
            }
            // a walk a presenter redirected answers false too: only when it left the sign-in nowhere, the store
            if (opened == null || !this.app.flip(opened) && !isReleased()) {
                new RestrictedKeys(this.app).flipReplacing();
            }
        } catch (RuntimeException failed) {
            try {
                this.app.undoSignIn();
            } catch (RuntimeException undoFailed) {
                failed.addSuppressed(undoFailed);
            }
            this.scope.error.set(8, PetshopApplication.unexpectedError(failed));
            LOG.error("The first screen did not open after the sign-in", failed);
        } finally {
            this.scope.busy.set(false);
        }
    }

    private void onForgot(String login) {
        new ForgotPasswordKeys(this.app).withLogin(login)
                .flip();
    }

    /** The seconds to wait the server asked for; {@code null} when it did not say. */
    private static Long secondsOf(ApiException refused) {
        try {
            var seconds = refused.params()
                    .get("seconds");
            return seconds == null ? null : Long.valueOf(seconds);
        } catch (NumberFormatException _) {
            return null;
        }
    }
}

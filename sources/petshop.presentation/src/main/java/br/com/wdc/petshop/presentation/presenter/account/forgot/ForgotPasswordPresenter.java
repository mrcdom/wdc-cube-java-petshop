package br.com.wdc.petshop.presentation.presenter.account.forgot;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.commons.lang.Spaces;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.petshop.api.account.PasswordRecover;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInKeys;

/**
 * The recovery of a password: asks the server (which, in the demonstration, accepts any login) and says the
 * instructions were sent. The login sent enters the address in place (a reload keeps it), not as a step of its own.
 */
public class ForgotPasswordPresenter extends AbstractCubePresenter<PetshopApplication, ForgotPasswordScope> {

    public ForgotPasswordPresenter(PetshopApplication app) {
        super(app, new ForgotPasswordScope());
        this.scope.onSend.bind(this::onSend);
        this.scope.onBack.bind(this::onBack);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new ForgotPasswordKeys(this.app, intent);
        var login = keys.login();
        this.scope.login.set(login == null ? "" : login);
        keys.showInParent(this.scope);
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new ForgotPasswordKeys(this.app, intent).withLogin(this.scope.login.get());
    }

    private void onSend(String login) {
        var trimmed = login == null ? "" : login.trim();
        this.scope.login.set(trimmed);
        this.scope.error.clear();
        if (Spaces.isBlank(trimmed) || trimmed.length() > ForgotPasswordKeys.LOGIN_MAX_LENGTH) {
            this.scope.error.set(1, Messages.errorSigninUnrecognized());
            return;
        }
        this.scope.busy.set(true);
        try {
            this.app.actions()
                    .run(new PasswordRecover().withLogin(trimmed));
        } catch (ApiException failed) {
            this.scope.error.set(2, PetshopApplication.unexpectedError(failed));
            return;
        } finally {
            this.scope.busy.set(false);
        }
        this.scope.sent.set(Messages.accountSent(trimmed));
        this.app.replaceHistoryEntry();
        this.app.updateHistory();
    }

    private void onBack() {
        new SignInKeys(this.app).flip();
    }
}

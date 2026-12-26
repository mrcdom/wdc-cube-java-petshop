package br.com.wdc.petshop.presentation.presenter.account;

import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.EmptyScope;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInKeys;

/** The account's door: a concept with no screen; going to it alone goes to the sign-in. */
public class AccountPresenter extends AbstractCubePresenter<PetshopApplication, EmptyScope> {

    public AccountPresenter(PetshopApplication app) {
        super(app, new EmptyScope());
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        if (deepest) {
            new SignInKeys(this.app, intent).flip();
            return false;
        }
        return true;
    }
}

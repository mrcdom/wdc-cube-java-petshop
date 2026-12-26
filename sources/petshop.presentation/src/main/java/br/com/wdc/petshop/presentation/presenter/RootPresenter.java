package br.com.wdc.petshop.presentation.presenter;

import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;

/**
 * The page: resumes the session once per run, and offers the levels below the page's body and its modal layer. The
 * root has no screen of its own: going to it goes on to the store, which shows the profile's first section, or sends
 * to the sign-in.
 */
public class RootPresenter extends AbstractCubePresenter<PetshopApplication, RootScope> {

    private final ScopeSlot contentSlot = this.scope.content::set;

    private final ScopeSlot modalSlot = this.scope.modal::set;

    public RootPresenter(PetshopApplication app) {
        super(app, app.getRootScope());
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        if (initialization) {
            // the session is what the store's guard decides with: restored before it runs
            this.app.resumeSession();
        }
        if (deepest) {
            new RestrictedKeys(this.app, intent).flip();
            return false;
        }
        new RootKeys(this.app, intent).withParentSlot(this.contentSlot)
                .withModalSlot(this.modalSlot);
        return true;
    }

    /** Shows {@code scope} as the page's body (a test, a host that draws before the first navigation). */
    void showContent(Scope scope) {
        this.contentSlot.setScope(scope);
    }
}

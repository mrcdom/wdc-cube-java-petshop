package br.com.wdc.petshop.presentation.presenter;

import java.util.Objects;

import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.session.SessionQuery;
import br.com.wdc.framework.api.session.SessionStructs.SessionUser;
import br.com.wdc.framework.commons.log.Log;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.presentation.Appearances;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;

/**
 * The page: resumes the session once per run, and offers the levels below the page's body and its modal layer. The root
 * has no screen of its own: going to it goes on to the store, which shows the profile's first section, or sends to the
 * sign-in.
 */
public class RootPresenter extends AbstractCubePresenter<PetshopApplication, RootScope> {

    private static final Log LOG = Log.getLogger(RootPresenter.class);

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
            this.scope.appearance.set(Appearances.read(this.app.clientPersistentStore()));
        }
        if (deepest) {
            new RestrictedKeys(this.app, intent).flip();
            return false;
        }
        new RootKeys(this.app, intent).withParentSlot(this.contentSlot)
                .withModalSlot(this.modalSlot);
        return true;
    }

    /**
     * Signs the user out unless their session still stands, as the same user: for when the user's sessions were ended
     * (the password, the profile or the login changed, or the user was deleted), or such a notice may have been missed.
     * A server out of reach leaves the user signed in: the next action tells.
     */
    public void signOutIfChanged() {
        var signedIn = this.app.user();
        if (signedIn == null) {
            return;
        }
        SessionUser now;
        try {
            now = this.app.actions()
                    .run(new SessionQuery())
                    .user();
        } catch (ApiException refused) {
            // an ended session: the runner of the actions has lost it already (framework ADR 0138)
            if (!refused.is(Api.Error.SESSION_EXPIRED)) {
                LOG.warn("The signed-in user could not be checked: {}", refused.getMessage());
            }
            return;
        } catch (RuntimeException unreachable) {
            LOG.warn("The signed-in user could not be checked: {}", unreachable.toString());
            return;
        }
        if (now == null || !Objects.equals(now.id(), signedIn.id())) {
            this.app.sessionLost();
        }
    }

    /** Shows {@code scope} as the page's body (a test, a host that draws before the first navigation). */
    void showContent(Scope scope) {
        this.contentSlot.setScope(scope);
    }
}

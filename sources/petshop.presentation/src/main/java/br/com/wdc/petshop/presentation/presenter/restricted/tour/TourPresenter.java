package br.com.wdc.petshop.presentation.presenter.restricted.tour;

import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedPresenter;

/**
 * The tour (Welcome): a dialog of the shell over the current screen. A child of the shell (framework ADR 0098), with
 * no place: opening it, turning its pages and closing it do not change the screen, which stays alive and drawn behind
 * it. The page is a parameter of the shell's.
 */
public class TourPresenter extends ChildPresenter<PetshopApplication, RestrictedPresenter, TourScope> {

    /** The modal layer, handed by the shell on each trip: where the tour shows itself, and leaves. */
    private ScopeSlot modalSlot;

    public TourPresenter(RestrictedPresenter owner) {
        super(owner, new TourScope());
        this.scope.onPage.bind(this::onPage);
        this.scope.onClose.bind(this::onClose);
    }

    private void onClose() {
        this.owner.closeTour();
    }

    /** Shows {@code page} (brought into range) in {@code modalSlot}. */
    public void show(int page, ScopeSlot modalSlot) {
        this.modalSlot = modalSlot;
        this.scope.page.set(Math.min(Math.max(page, 1), TourScope.PAGE_COUNT));
        modalSlot.setScope(this.scope);
    }

    /** The page on show. */
    public int page() {
        return this.scope.page.get();
    }

    @Override
    public void release() {
        // only while the layer is still the tour's: a dialog of a screen may have taken it since
        if (this.modalSlot != null && this.app.getRootScope().modal.get() == this.scope) {
            this.modalSlot.setScope(null);
        }
        super.release();
    }

    private void onPage(Integer page) {
        if (page == null || page < 1 || page > TourScope.PAGE_COUNT || page == this.page()) {
            return;
        }
        this.scope.page.set(page);
        // the same screen: the address follows, with no navigation
        this.app.updateHistory();
    }
}

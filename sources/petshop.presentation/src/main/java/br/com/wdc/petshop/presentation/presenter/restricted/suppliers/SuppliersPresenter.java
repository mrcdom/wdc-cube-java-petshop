package br.com.wdc.petshop.presentation.presenter.restricted.suppliers;

import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.list.SupplierListKeys;

/**
 * The section {@code suppliers}, which draws nothing: it asks the shell to enter, owns the list's state (read from the
 * address, published to it) and, alone on the path, goes on to the list. The list and the record are its children.
 */
public class SuppliersPresenter extends AbstractCubePresenter<PetshopApplication, SuppliersScope> {

    public SuppliersPresenter(PetshopApplication app) {
        super(app, new SuppliersScope());
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new SuppliersKeys(this.app, intent);
        if (!new RestrictedKeys(this.app, intent).owner()
                .allowEntry(Section.SUPPLIERS, intent)) {
            return false;
        }
        keys.withConcept(this);
        moveTo(new SuppliersWhere(keys.search(), keys.page()));
        if (deepest) {
            // the section alone is no screen: the list, with the intent in transit
            this.app.flip(SupplierListKeys.PLACE, intent);
            return false;
        }
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        var where = where();
        new SuppliersKeys(this.app, intent).withSearch(where.search())
                .withPage(where.page());
    }

    /** Where the list is. */
    public SuppliersWhere where() {
        return new SuppliersWhere(this.scope.search.get(), this.scope.page.get());
    }

    /** The list hands its state back, before the address is published. */
    public void moveTo(SuppliersWhere where) {
        this.scope.search.set(where.search());
        this.scope.page.set(where.page());
    }
}

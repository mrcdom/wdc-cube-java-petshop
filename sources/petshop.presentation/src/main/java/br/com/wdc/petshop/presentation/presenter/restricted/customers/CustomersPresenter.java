package br.com.wdc.petshop.presentation.presenter.restricted.customers;

import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.list.CustomerListKeys;

/**
 * The section {@code customers}, which draws nothing: it asks the shell to enter, owns the list's state (read from
 * the address, published to it) and, alone on the path, goes on to the list. The list and the record are its
 * children: they find it in the keys ({@link CustomersKeys#concept}) and hand it the state they change.
 */
public class CustomersPresenter extends AbstractCubePresenter<PetshopApplication, CustomersScope> {

    public CustomersPresenter(PetshopApplication app) {
        super(app, new CustomersScope());
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new CustomersKeys(this.app, intent);
        var shell = new RestrictedKeys(this.app, intent).owner();
        if (!shell.allowEntry(Section.CUSTOMERS, intent)) {
            return false;
        }
        keys.withConcept(this);
        moveTo(new CustomersWhere(keys.search(), keys.situation(), keys.unitFilter(), keys.page(), keys.sort()));
        if (deepest) {
            // the section alone is no screen: the list, with the intent in transit
            this.app.flip(CustomerListKeys.PLACE, intent);
            return false;
        }
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        var where = where();
        new CustomersKeys(this.app, intent).withSearch(where.search())
                .withSituation(where.situation())
                .withUnitFilter(where.unit())
                .withPage(where.page())
                .withSort(where.sort());
    }

    /** Where the list is. */
    public CustomersWhere where() {
        var s = this.scope;
        return new CustomersWhere(s.search.get(), s.situation.get(), s.unit.get(), s.page.get(), s.sort.get());
    }

    /** The list hands its state back, before the address is published. */
    public void moveTo(CustomersWhere where) {
        this.scope.search.set(where.search());
        this.scope.situation.set(where.situation());
        this.scope.unit.set(where.unit());
        this.scope.page.set(where.page());
        this.scope.sort.set(where.sort());
    }
}

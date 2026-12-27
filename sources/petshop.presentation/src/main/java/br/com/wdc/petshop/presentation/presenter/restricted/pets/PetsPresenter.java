package br.com.wdc.petshop.presentation.presenter.restricted.pets;

import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.pets.list.PetListKeys;

/**
 * The section {@code pets}, which draws nothing: it asks the shell to enter, owns the list's state (read from the
 * address, published to it) and, alone on the path, goes on to the list. The list and the record are its children.
 */
public class PetsPresenter extends AbstractCubePresenter<PetshopApplication, PetsScope> {

    public PetsPresenter(PetshopApplication app) {
        super(app, new PetsScope());
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new PetsKeys(this.app, intent);
        if (!new RestrictedKeys(this.app, intent).owner()
                .allowEntry(Section.PETS, intent)) {
            return false;
        }
        keys.withConcept(this);
        moveTo(new PetsWhere(keys.search(), keys.species(), keys.size(), keys.page(), keys.view()));
        if (deepest) {
            // the section alone is no screen: the list, with the intent in transit
            this.app.flip(PetListKeys.PLACE, intent);
            return false;
        }
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        var where = where();
        new PetsKeys(this.app, intent).withSearch(where.search())
                .withSpecies(where.species())
                .withSize(where.size())
                .withPage(where.page())
                .withView(where.view());
    }

    /** Where the list is. */
    public PetsWhere where() {
        var s = this.scope;
        return new PetsWhere(s.search.get(), s.species.get(), s.size.get(), s.page.get(), s.view.get());
    }

    /** The list hands its state back, before the address is published. */
    public void moveTo(PetsWhere where) {
        this.scope.search.set(where.search());
        this.scope.species.set(where.species());
        this.scope.size.set(where.size());
        this.scope.page.set(where.page());
        this.scope.view.set(where.view());
    }
}

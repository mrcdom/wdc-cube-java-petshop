package br.com.wdc.petshop.presentation.presenter.restricted.pets.list;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.pets.PetsKeys;

/** The pets' list: its state is the section's ({@link PetsKeys}). */
public class PetListKeys extends PetsKeys {

    public static final String PREFIX = "pq";

    public static final CubePlace PLACE = PetsKeys.PLACE.child("pets-list", PetListPresenter::new);

    public PetListKeys(PetshopApplication app) {
        this(app, null);
    }

    public PetListKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }
}

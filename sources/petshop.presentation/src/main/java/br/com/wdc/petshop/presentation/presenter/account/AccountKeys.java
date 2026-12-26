package br.com.wdc.petshop.presentation.presenter.account;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.RootKeys;

/** The account's door: open to whoever is not signed in. No names of its own. */
public class AccountKeys extends RootKeys {

    public static final String PREFIX = "co";

    public static final CubePlace PLACE = RootKeys.PLACE.child("account", AccountPresenter::new);

    public AccountKeys(PetshopApplication app) {
        this(app, null);
    }

    public AccountKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    protected AccountKeys(PetshopApplication app, CubeIntent intent, CubePlace place) {
        super(app, intent, place);
    }
}

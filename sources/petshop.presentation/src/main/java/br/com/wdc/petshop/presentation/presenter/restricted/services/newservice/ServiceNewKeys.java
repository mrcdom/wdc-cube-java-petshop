package br.com.wdc.petshop.presentation.presenter.restricted.services.newservice;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.services.ServicesKeys;

/** A new service, in a dialog over the price table: no names of its own. */
public class ServiceNewKeys extends ServicesKeys {

    public static final String PREFIX = "sn";

    public static final CubePlace PLACE = ServicesKeys.PLACE.child("services-new", ServiceNewPresenter::new);

    public ServiceNewKeys(PetshopApplication app) {
        this(app, null);
    }

    public ServiceNewKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }
}

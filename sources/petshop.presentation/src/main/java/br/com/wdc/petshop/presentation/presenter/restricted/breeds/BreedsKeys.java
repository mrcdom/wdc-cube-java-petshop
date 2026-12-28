package br.com.wdc.petshop.presentation.presenter.restricted.breeds;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;

/** The section {@code breeds}: the breed in focus. */
public class BreedsKeys extends RestrictedKeys {

    public static final String PREFIX = "rc";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("breeds", BreedsPresenter::new);

    private static final class P {
        static final String BREED = PREFIX + "-breed";
    }

    public BreedsKeys(PetshopApplication app) {
        this(app, null);
    }

    public BreedsKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    /** A positive breed id; {@code null}: none in focus. */
    public Long breed() {
        var id = intent().getParameterAsLong(P.BREED, null);
        return id != null && id > 0 ? id : null;
    }

    public BreedsKeys withBreed(Long breed) {
        intent().setParameter(P.BREED, breed != null && breed > 0 ? breed : null);
        return this;
    }
}

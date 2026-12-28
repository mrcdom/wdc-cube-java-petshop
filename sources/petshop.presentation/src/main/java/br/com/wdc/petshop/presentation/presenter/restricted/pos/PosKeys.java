package br.com.wdc.petshop.presentation.presenter.restricted.pos;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;

/**
 * The section {@code pos}: the draft sale (the cart lives on the server: its number is enough to reopen it) and the
 * point of sale itself, the owner the payment tells of a sale paid.
 */
public class PosKeys extends RestrictedKeys {

    public static final String PREFIX = "pv";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("pos", PosPresenter::new);

    private static final class P {
        static final String SALE = PREFIX + "-sale";
    }

    private static final class A {
        /** The point of sale, the owner the payment tells of a sale paid. */
        static final String OWNER = PREFIX + "-owner";
    }

    public PosKeys(PetshopApplication app) {
        this(app, null);
    }

    public PosKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    protected PosKeys(PetshopApplication app, CubeIntent intent, CubePlace place) {
        super(app, intent, place);
    }

    /** The draft: a positive id; {@code null}: an empty cart, nothing on the server yet. */
    public Long sale() {
        var id = intent().getParameterAsLong(P.SALE, null);
        return id != null && id > 0 ? id : null;
    }

    public PosKeys withSale(Long sale) {
        intent().setParameter(P.SALE, sale);
        return this;
    }

    /** The point of sale, owner of the payment below it, while it is on the path. */
    public PosPresenter owner() {
        return (PosPresenter) intent().getAttribute(A.OWNER);
    }

    public PosKeys withOwner(PosPresenter owner) {
        intent().setAttribute(A.OWNER, owner);
        return this;
    }
}

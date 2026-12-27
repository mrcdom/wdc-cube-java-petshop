package br.com.wdc.petshop.presentation.presenter.restricted.suppliers.detail.order;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.detail.SupplierDetailKeys;

/** A purchase order of the record's supplier, in a dialog over the record: the order; none, a new one. */
public class SupplierOrderKeys extends SupplierDetailKeys {

    public static final String PREFIX = "fp";

    public static final CubePlace PLACE = SupplierDetailKeys.PLACE.child("suppliers-order",
            SupplierOrderPresenter::new);

    private static final class P {
        static final String ORDER = PREFIX + "-order";
    }

    public SupplierOrderKeys(PetshopApplication app) {
        this(app, null);
    }

    public SupplierOrderKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    /** A positive order id; {@code null}: a new order. */
    public Long order() {
        var id = intent().getParameterAsLong(P.ORDER, null);
        return id != null && id > 0 ? id : null;
    }

    public SupplierOrderKeys withOrder(Long order) {
        intent().setParameter(P.ORDER, order);
        return this;
    }
}

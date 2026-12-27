package br.com.wdc.petshop.presentation.presenter.restricted.sales.detail;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.sales.SalesKeys;

/** A sale, in a dialog over the sales' list. */
public class SaleDetailKeys extends SalesKeys {

    public static final String PREFIX = "vt";

    public static final CubePlace PLACE = SalesKeys.PLACE.child("sales-detail", SaleDetailPresenter::new);

    private static final class P {
        static final String SALE = PREFIX + "-sale";
    }

    public SaleDetailKeys(PetshopApplication app) {
        this(app, null);
    }

    public SaleDetailKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    /** A positive sale id; {@code null} when the address carries none it can use. */
    public Long sale() {
        var id = intent().getParameterAsLong(P.SALE, null);
        return id != null && id > 0 ? id : null;
    }

    public SaleDetailKeys withSale(Long sale) {
        intent().setParameter(P.SALE, sale);
        return this;
    }
}

package br.com.wdc.petshop.presentation.presenter.restricted.pos.payment;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.PosKeys;

/** The payment of the point of sale's draft, in a dialog over the cart: the method chosen. */
public class PosPaymentKeys extends PosKeys {

    public static final String PREFIX = "pg";

    public static final CubePlace PLACE = PosKeys.PLACE.child("pos-payment", PosPaymentPresenter::new);

    private static final class P {
        static final String METHOD = PREFIX + "-method";
    }

    public PosPaymentKeys(PetshopApplication app) {
        this(app, null);
    }

    public PosPaymentKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    /** One of the payment methods; {@code null}: none chosen. */
    public String method() {
        var method = intent().getParameterAsString(P.METHOD, null);
        return method != null && SaleStructs.METHODS.contains(method) ? method : null;
    }

    public PosPaymentKeys withMethod(String method) {
        intent().setParameter(P.METHOD, method);
        return this;
    }
}

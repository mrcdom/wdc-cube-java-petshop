package br.com.wdc.petshop.presentation.presenter.restricted.pos.receipt;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.PosKeys;

/** The receipt of a sale the point of sale just took, in a dialog over the (empty) cart. */
public class PosReceiptKeys extends PosKeys {

    public static final String PREFIX = "pz";

    public static final CubePlace PLACE = PosKeys.PLACE.child("pos-receipt", PosReceiptPresenter::new);

    private static final class P {
        static final String SALE = PREFIX + "-sale";
    }

    public PosReceiptKeys(PetshopApplication app) {
        this(app, null);
    }

    public PosReceiptKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    /** The sale: a positive id; {@code null} when the address carries none. */
    public Long receiptSale() {
        var id = intent().getParameterAsLong(P.SALE, null);
        return id != null && id > 0 ? id : null;
    }

    public PosReceiptKeys withReceiptSale(Long sale) {
        intent().setParameter(P.SALE, sale);
        return this;
    }

    @Override
    public PosReceiptKeys withSale(Long sale) {
        super.withSale(sale);
        return this;
    }
}

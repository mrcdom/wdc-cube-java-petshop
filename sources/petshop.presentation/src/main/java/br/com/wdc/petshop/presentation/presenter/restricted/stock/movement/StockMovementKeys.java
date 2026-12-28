package br.com.wdc.petshop.presentation.presenter.restricted.stock.movement;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.api.stock.StockStructs;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockKeys;

/** A movement of a product's stock, in a dialog over the stock: the product (none: the dialog asks), and the kind. */
public class StockMovementKeys extends StockKeys {

    public static final String PREFIX = "em";

    public static final CubePlace PLACE = StockKeys.PLACE.child("stock-movement", StockMovementPresenter::new);

    /** The kind when the address carries none: stays out of it. */
    public static final String DEFAULT_KIND = "IN";

    private static final class P {
        static final String PRODUCT = PREFIX + "-product";
        static final String KIND = PREFIX + "-kind";
    }

    public StockMovementKeys(PetshopApplication app) {
        this(app, null);
    }

    public StockMovementKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    /** A positive product id; {@code null}: the dialog asks for one. */
    public Long product() {
        var id = intent().getParameterAsLong(P.PRODUCT, null);
        return id != null && id > 0 ? id : null;
    }

    public StockMovementKeys withProduct(Long product) {
        intent().setParameter(P.PRODUCT, product);
        return this;
    }

    /** IN, OUT or ADJUSTMENT. */
    public String kind() {
        return kindOf(intent().getParameterAsString(P.KIND, null));
    }

    public StockMovementKeys withKind(String kind) {
        var chosen = kindOf(kind);
        intent().setParameter(P.KIND, chosen.equals(DEFAULT_KIND) ? null : chosen);
        return this;
    }

    /** A kind's code when it is one of {@link StockStructs#KINDS}; the default otherwise. */
    public static String kindOf(String text) {
        return text != null && StockStructs.KINDS.contains(text) ? text : DEFAULT_KIND;
    }
}

package br.com.wdc.petshop.presentation.presenter.restricted.stock.movement;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.api.stock.StockStructs.StockMovementKind;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockKeys;

/** A movement of a product's stock, in a dialog over the stock: the product (none: the dialog asks), and the kind. */
public class StockMovementKeys extends StockKeys {

    public static final String PREFIX = "em";

    public static final CubePlace PLACE = StockKeys.PLACE.child("stock-movement", StockMovementPresenter::new);

    /** The kind when the address carries none: stays out of it. */
    public static final StockMovementKind DEFAULT_KIND = StockMovementKind.IN;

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
    public StockMovementKind kind() {
        var kind = codeOf(StockMovementKind.class, intent().getParameterAsString(P.KIND, null));
        return kind == null ? DEFAULT_KIND : kind;
    }

    public StockMovementKeys withKind(StockMovementKind kind) {
        intent().setParameter(P.KIND, kind == null || kind == DEFAULT_KIND ? null : kind.name());
        return this;
    }
}

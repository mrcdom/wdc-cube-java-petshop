package br.com.wdc.petshop.presentation.presenter.restricted.stock.count;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockKeys;

/** An inventory count of a category, in a dialog over the stock: the category (none: the dialog asks). */
public class StockCountKeys extends StockKeys {

    public static final String PREFIX = "ei";

    public static final CubePlace PLACE = StockKeys.PLACE.child("stock-count", StockCountPresenter::new);

    private static final class P {
        static final String CATEGORY = PREFIX + "-category";
    }

    public StockCountKeys(PetshopApplication app) {
        this(app, null);
    }

    public StockCountKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    /** A positive category id; {@code null}: none chosen. */
    public Long category() {
        var id = intent().getParameterAsLong(P.CATEGORY, null);
        return id != null && id > 0 ? id : null;
    }

    public StockCountKeys withCategory(Long category) {
        intent().setParameter(P.CATEGORY, category);
        return this;
    }
}

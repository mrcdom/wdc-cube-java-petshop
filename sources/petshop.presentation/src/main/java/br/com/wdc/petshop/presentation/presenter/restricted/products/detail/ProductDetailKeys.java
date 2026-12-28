package br.com.wdc.petshop.presentation.presenter.restricted.products.detail;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductRow;
import br.com.wdc.petshop.presentation.Coded;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.products.ProductsKeys;

/** A product's record: the product (none: a new one) and the tab; the row the list opened it from, at hand. */
public class ProductDetailKeys extends ProductsKeys {

    public static final String PREFIX = "pd";

    public static final CubePlace PLACE = ProductsKeys.PLACE.child("products-detail", ProductDetailPresenter::new);

    private static final class P {
        static final String PRODUCT = PREFIX + "-product";
        static final String TAB = PREFIX + "-tab";
    }

    private static final class A {
        /** The row the list opened the record from. */
        static final String ROW = PREFIX + "-row";
    }

    public ProductDetailKeys(PetshopApplication app) {
        this(app, null);
    }

    public ProductDetailKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    /** A positive product id; {@code null}: a new product. */
    public Long product() {
        var id = intent().getParameterAsLong(P.PRODUCT, null);
        return id != null && id > 0 ? id : null;
    }

    public ProductDetailKeys withProduct(Long product) {
        intent().setParameter(P.PRODUCT, product);
        return this;
    }

    /** The tab on show; the first when the address names none. */
    public ProductDetailTab tab() {
        return Coded.of(ProductDetailTab.class, intent().getParameterAsString(P.TAB, null), ProductDetailTab.DATA);
    }

    public ProductDetailKeys withTab(ProductDetailTab tab) {
        intent().setParameter(P.TAB, Coded.inAddress(tab, ProductDetailTab.DATA));
        return this;
    }

    public ProductRow row() {
        return (ProductRow) intent().getAttribute(A.ROW);
    }

    public ProductDetailKeys withRow(ProductRow row) {
        intent().setAttribute(A.ROW, row);
        return this;
    }
}

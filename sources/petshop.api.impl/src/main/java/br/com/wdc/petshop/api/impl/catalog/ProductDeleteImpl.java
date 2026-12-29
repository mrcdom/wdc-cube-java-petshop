package br.com.wdc.petshop.api.impl.catalog;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.catalog.ProductDelete;
import br.com.wdc.petshop.api.catalog.ProductDelete.Deleted;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductCriteria;
import br.com.wdc.petshop.domain.sale.SaleCriteria;
import br.com.wdc.petshop.domain.stocklevel.StockLevelCriteria;

/** Deletes a product with no sales, its stock along; one with sales stays, deactivated. */
public final class ProductDeleteImpl implements ApiCall<ProductDelete, Deleted> {

    private final ApiContext context;

    private final Repos repos;

    ProductDeleteImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public Deleted run(ProductDelete action) {
        this.context.requireRole(ProductDelete.ROLES);
        var products = this.repos.products();
        var product = new AuxProductLookup(this.repos).find(action.productId());
        if (this.repos.sales()
                .count(new SaleCriteria().withProductId(product.id())) > 0) {
            products.update(new Product()
                    .withId(product.id())
                    .withActive(false), product, AuxProductRows.recordProjection());
            return new Deleted(true);
        }
        this.repos.stockLevels()
                .delete(new StockLevelCriteria().withProductId(product.id()));
        products.delete(new ProductCriteria().withProductId(product.id()));
        return new Deleted(false);
    }
}

package br.com.wdc.petshop.api.impl.catalog;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.catalog.ProductDelete;
import br.com.wdc.petshop.api.catalog.ProductDelete.Deleted;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductCriteria;
import br.com.wdc.petshop.domain.product.ProductRepository;
import br.com.wdc.petshop.domain.sale.SaleCriteria;
import br.com.wdc.petshop.domain.sale.SaleRepository;
import br.com.wdc.petshop.domain.stocklevel.StockLevelCriteria;
import br.com.wdc.petshop.domain.stocklevel.StockLevelRepository;

/** Deletes a product with no sales, its stock along; one with sales stays, deactivated. */
public final class ProductDeleteImpl implements ApiImpl<ProductDelete, Deleted> {

    @Override
    public Deleted run(ProductDelete action, ApiContext context) {
        context.requireRole(ProductDelete.ROLES);
        var ambient = PetshopAmbients.of(context);
        var products = ProductRepository.BEAN.get()
                .with(ambient);
        var product = new AuxProductLookup(ambient).find(action.productId());
        if (SaleRepository.BEAN.get()
                .with(ambient)
                .count(new SaleCriteria().withProductId(product.id())) > 0) {
            products.update(new Product().withId(product.id())
                    .withActive(false), product, AuxProductRows.recordProjection());
            return new Deleted(true);
        }
        StockLevelRepository.BEAN.get()
                .with(ambient)
                .delete(new StockLevelCriteria().withProductId(product.id()));
        products.delete(new ProductCriteria().withProductId(product.id()));
        return new Deleted(false);
    }
}

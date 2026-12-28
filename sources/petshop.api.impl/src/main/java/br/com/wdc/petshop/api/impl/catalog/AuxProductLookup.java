package br.com.wdc.petshop.api.impl.catalog;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.petshop.api.catalog.CatalogStructs;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductRow;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductRepository;

/** Finds a product, in the request's ambient; {@code PRODUCT_NOT_FOUND} when there is none. */
final class AuxProductLookup {

    private final ProductRepository products;

    AuxProductLookup(PetshopAmbient ambient) {
        this.products = ProductRepository.BEAN.get()
                .with(ambient);
    }

    /** The product's record; {@code PRODUCT_NOT_FOUND} when there is none. */
    Product find(Long productId) {
        var product = productId == null ? null : this.products.fetchById(productId, AuxProductRows.recordProjection());
        if (product == null) {
            throw new ApiException(CatalogStructs.Error.PRODUCT_NOT_FOUND);
        }
        return product;
    }

    /** The product's row, as the list shows it. */
    ProductRow row(long productId, AuxCategoryTree categories) {
        var product = this.products.fetchById(productId, AuxProductRows.rowProjection());
        return AuxProductRows.rowOf(product, categories);
    }
}

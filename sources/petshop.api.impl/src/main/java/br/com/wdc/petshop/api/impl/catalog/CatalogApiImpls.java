package br.com.wdc.petshop.api.impl.catalog;

import br.com.wdc.framework.api.server.ApiRegistry;
import br.com.wdc.petshop.api.catalog.CategoryQuery;
import br.com.wdc.petshop.api.catalog.ProductGet;
import br.com.wdc.petshop.api.catalog.ProductQuery;

/** The implementations of the subject {@code catalog}. */
public final class CatalogApiImpls {

    private CatalogApiImpls() {
    }

    public static ApiRegistry register(ApiRegistry registry) {
        return registry.register(ProductQuery.CONTRACT, new ProductQueryImpl())
                .register(CategoryQuery.CONTRACT, new CategoryQueryImpl())
                .register(ProductGet.CONTRACT, new ProductGetImpl());
    }
}

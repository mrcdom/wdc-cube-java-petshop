package br.com.wdc.petshop.api.impl.catalog;

import br.com.wdc.framework.api.server.ApiRegistry;

import br.com.wdc.petshop.api.catalog.CategoryQuery;
import br.com.wdc.petshop.api.catalog.CategoryUpdate;
import br.com.wdc.petshop.api.catalog.ProductCreate;
import br.com.wdc.petshop.api.catalog.ProductDelete;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet;
import br.com.wdc.petshop.api.catalog.ProductGet;
import br.com.wdc.petshop.api.catalog.ProductImport;
import br.com.wdc.petshop.api.catalog.ProductQuery;
import br.com.wdc.petshop.api.catalog.ProductSuggest;
import br.com.wdc.petshop.api.catalog.ProductUpdate;
import br.com.wdc.petshop.api.catalog.TagQuery;

/** The implementations of the subject {@code catalog}. */
public final class CatalogApiImpls {

    private CatalogApiImpls() {
    }

    public static ApiRegistry register(ApiRegistry registry) {
        return registry.register(ProductQuery.CONTRACT, new ProductQueryImpl())
                .register(CategoryQuery.CONTRACT, new CategoryQueryImpl())
                .register(ProductGet.CONTRACT, new ProductGetImpl())
                .register(ProductFacetsGet.CONTRACT, new ProductFacetsGetImpl())
                .register(ProductSuggest.CONTRACT, new ProductSuggestImpl())
                .register(TagQuery.CONTRACT, new TagQueryImpl())
                .register(ProductCreate.CONTRACT, new ProductCreateImpl())
                .register(ProductUpdate.CONTRACT, new ProductUpdateImpl())
                .register(ProductDelete.CONTRACT, new ProductDeleteImpl())
                .register(ProductImport.CONTRACT, new ProductImportImpl())
                .register(CategoryUpdate.CONTRACT, new CategoryUpdateImpl());
    }
}

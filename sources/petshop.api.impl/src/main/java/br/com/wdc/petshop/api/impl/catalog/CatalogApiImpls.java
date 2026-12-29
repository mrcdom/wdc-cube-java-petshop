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
        return registry.register(ProductQuery.CONTRACT, ProductQueryImpl::new)
                .register(CategoryQuery.CONTRACT, CategoryQueryImpl::new)
                .register(ProductGet.CONTRACT, ProductGetImpl::new)
                .register(ProductFacetsGet.CONTRACT, ProductFacetsGetImpl::new)
                .register(ProductSuggest.CONTRACT, ProductSuggestImpl::new)
                .register(TagQuery.CONTRACT, TagQueryImpl::new)
                .register(ProductCreate.CONTRACT, ProductCreateImpl::new)
                .register(ProductUpdate.CONTRACT, ProductUpdateImpl::new)
                .register(ProductDelete.CONTRACT, ProductDeleteImpl::new)
                .register(ProductImport.CONTRACT, ProductImportImpl::new)
                .register(CategoryUpdate.CONTRACT, CategoryUpdateImpl::new);
    }
}

package br.com.wdc.petshop.api.impl.catalog;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.catalog.ProductQuery;
import br.com.wdc.petshop.api.catalog.ProductQuery.ProductPage;
import br.com.wdc.petshop.api.catalog.ProductQuery.ProductRow;
import br.com.wdc.petshop.api.impl.Pages;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.domain.SortTerm;
import br.com.wdc.petshop.domain.category.Category;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductCriteria;
import br.com.wdc.petshop.domain.product.ProductRepository;
import br.com.wdc.petshop.domain.supplier.Supplier;

/** A page of products, by name in the request's language, for any member of the staff. */
public final class ProductQueryImpl implements ApiImpl<ProductQuery, ProductPage> {

    @Override
    public ProductPage run(ProductQuery action, ApiContext context) {
        context.requireUser();
        var pv = ProjectionValues.INSTANCE;
        var products = ProductRepository.BEAN.get()
                .with(PetshopAmbients.of(context)
                        .withStockUnit(action.unitId()));
        var criteria = new ProductCriteria().withSearch(action.search())
                .withSupplierId(action.supplierId())
                .withActive(action.active())
                .withOrderBy(SortTerm.asc(ProductCriteria.Field.NAME));
        var total = products.count(criteria);
        var pages = Pages.of(action.page(), action.size(), ProductQuery.DEFAULT_SIZE, total);
        var rows = products.fetch(criteria.withProjection(new Product()
                .withId(pv.i64)
                .withSku(pv.str)
                .withEan(pv.str)
                .withName(pv.str)
                .withPrice(pv.i32)
                .withCost(pv.i32)
                .withStock(pv.i32)
                .withActive(pv.bool)
                .withSupplier(new Supplier().withId(pv.i64))
                .withCategory(new Category().withId(pv.i64)
                        .withName(pv.str))), pages.offset(), pages.size())
                .stream()
                .map(product -> new ProductRow(product.id(), product.sku(), product.ean() == null ? "" : product.ean(),
                        product.name(), product.price(), product.cost(), product.stock(), product.active(), product
                                .supplier()
                                .id(),
                        product.category() == null || product.category()
                                .name() == null ? "" : product.category()
                                        .name()))
                .toList();
        return new ProductPage(rows, pages.page(), pages.totalPages(), total);
    }
}

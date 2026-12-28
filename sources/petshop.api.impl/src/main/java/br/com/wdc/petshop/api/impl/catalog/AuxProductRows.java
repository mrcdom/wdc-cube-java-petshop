package br.com.wdc.petshop.api.impl.catalog;

import java.util.List;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductRow;
import br.com.wdc.petshop.api.catalog.CatalogStructs;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.domain.category.Category;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductTag;
import br.com.wdc.petshop.domain.stocklevel.StockStatus;
import br.com.wdc.petshop.domain.supplier.Supplier;

/** A product mapped: the projections the actions read it with, and its row as the list shows it. */
final class AuxProductRows {

    private AuxProductRows() {
    }

    /** A record's projection: what a registration writes. */
    static Product recordProjection() {
        var pv = ProjectionValues.INSTANCE;
        return new Product().withId(pv.i64)
                .withSku(pv.str)
                .withEan(pv.str)
                .withName(pv.str)
                .withCategory(new Category().withId(pv.i64))
                .withSupplier(new Supplier().withId(pv.i64))
                .withTags(pv.singletonList(new ProductTag().withTag(pv.str), null))
                .withPrice(pv.i32)
                .withCost(pv.i32)
                .withActive(pv.bool);
    }

    /** A row's projection: the product, its category's and supplier's names, its tags and stock. */
    static Product rowProjection() {
        var pv = ProjectionValues.INSTANCE;
        return new Product().withId(pv.i64)
                .withSku(pv.str)
                .withEan(pv.str)
                .withName(pv.str)
                .withLine(pv.str)
                .withCategory(new Category().withId(pv.i64)
                        .withName(pv.str))
                .withTags(pv.singletonList(new ProductTag().withTag(pv.str), null))
                .withPrice(pv.i32)
                .withCost(pv.i32)
                .withSupplier(new Supplier().withId(pv.i64)
                        .withName(pv.str))
                .withActive(pv.bool)
                .withStock(pv.i32)
                .withMinimum(pv.i32);
    }

    static ProductRow rowOf(Product product, AuxCategoryTree categories) {
        var categoryId = product.category() == null ? null
                : product.category()
                        .id();
        var stock = product.stock() == null ? 0 : product.stock();
        var minimum = product.minimum() == null ? 0 : product.minimum();
        return new ProductRow(product.id(), text(product.sku()), text(product.ean()), text(product.name()), text(product
                .line()), categoryId,
                product.category() == null ? ""
                        : text(product.category()
                                .name()),
                categories.pathOf(categoryId), product.tags() == null ? List.of()
                        : product.tags()
                                .stream()
                                .map(ProductTag::tag)
                                .toList(),
                product.price(), product.cost(), product.supplier() == null ? null
                        : product.supplier()
                                .id(),
                product.supplier() == null ? ""
                        : text(product.supplier()
                                .name()),
                product.active(), stock, minimum, Codes.as(CatalogStructs.StockStatus.class, StockStatus.of(stock,
                        minimum)));
    }

    static String text(String value) {
        return value == null ? "" : value;
    }
}

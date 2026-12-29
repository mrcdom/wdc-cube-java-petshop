package br.com.wdc.petshop.api.impl.catalog;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.util.List;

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
        return new Product()
                .withId(PV.i64)
                .withSku(PV.str)
                .withEan(PV.str)
                .withName(PV.str)
                .withCategory(new Category().withId(PV.i64))
                .withSupplier(new Supplier().withId(PV.i64))
                .withTags(PV.singletonList(new ProductTag().withTag(PV.str), null))
                .withPrice(PV.i32)
                .withCost(PV.i32)
                .withActive(PV.bool);
    }

    /** A row's projection: the product, its category's and supplier's names, its tags and stock. */
    static Product rowProjection() {
        return new Product()
                .withId(PV.i64)
                .withSku(PV.str)
                .withEan(PV.str)
                .withName(PV.str)
                .withLine(PV.str)
                .withCategory(new Category()
                        .withId(PV.i64)
                        .withName(PV.str))
                .withTags(PV.singletonList(new ProductTag().withTag(PV.str), null))
                .withPrice(PV.i32)
                .withCost(PV.i32)
                .withSupplier(new Supplier()
                        .withId(PV.i64)
                        .withName(PV.str))
                .withActive(PV.bool)
                .withStock(PV.i32)
                .withMinimum(PV.i32);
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

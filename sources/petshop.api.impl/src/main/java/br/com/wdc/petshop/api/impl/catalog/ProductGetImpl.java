package br.com.wdc.petshop.api.impl.catalog;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductDetail;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductLevel;
import br.com.wdc.petshop.api.catalog.CatalogStructs;
import br.com.wdc.petshop.api.catalog.ProductGet;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.domain.category.Category;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductTag;
import br.com.wdc.petshop.domain.stocklevel.StockLevel;
import br.com.wdc.petshop.domain.stocklevel.StockStatus;
import br.com.wdc.petshop.domain.supplier.Supplier;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.i18n.Collation;

/** A product, for any member of the staff: its category and path, its supplier, its stock at each unit. */
public final class ProductGetImpl implements ApiCall<ProductGet, ProductDetail> {

    private final ApiContext context;

    private final Repos repos;

    ProductGetImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public ProductDetail run(ProductGet action) {
        this.context.requireUser();
        var product = action.productId() == null ? null
                : this.repos.products()
                        .fetchById(action.productId(), detailProjection());
        if (product == null) {
            throw new ApiException(CatalogStructs.Error.PRODUCT_NOT_FOUND);
        }
        var categoryId = product.category() == null ? null
                : product.category()
                        .id();
        return detailOf(product, categoryId, AuxCategoryTree.read(this.repos)
                .pathOf(categoryId));
    }

    /** The product's detail, its category's path from the root, its levels by unit's name. */
    private ProductDetail detailOf(Product product, Long categoryId, List<String> categoryPath) {
        var stock = product.stock() == null ? 0 : product.stock();
        var minimum = product.minimum() == null ? 0 : product.minimum();
        var tags = product.tags() == null ? List.<String>of()
                : product.tags()
                        .stream()
                        .map(ProductTag::tag)
                        .toList();
        return new ProductDetail(product.id(), text(product.sku()), text(product.ean()), text(product.name()), text(
                product.line()), categoryId,
                product.category() == null ? ""
                        : text(product.category()
                                .name()),
                categoryPath, tags, product.price(), product.cost(), product.supplier() == null ? null
                        : product.supplier()
                                .id(),
                product.supplier() == null ? ""
                        : text(product.supplier()
                                .name()),
                product.active(), stock, minimum, Codes.as(CatalogStructs.StockStatus.class, StockStatus.of(stock,
                        minimum)),
                levelsOf(product));
    }

    /** Its stock at each unit, by the unit's name in the request's language. */
    private List<ProductLevel> levelsOf(Product product) {
        var collator = Collation.of(this.context.language());
        var levels = product.stockLevels() == null ? List.<StockLevel>of() : product.stockLevels();
        return levels.stream()
                .sorted(Comparator.comparing(level -> text(level.unit()
                        .name()), collator))
                .map(level -> new ProductLevel(level.unit()
                        .id(),
                        text(level.unit()
                                .name()),
                        level.quantity(), level.minimum(), text(level.batch()), level.expires() == null ? null
                                : level.expires()
                                        .toString(),
                        Codes.as(CatalogStructs.StockStatus.class, StockStatus.of(level.quantity(), level
                                .minimum()))))
                .toList();
    }

    /** The product's detail: its data, its category, tags and supplier, and its stock at each unit. */
    private static Product detailProjection() {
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
                .withMinimum(PV.i32)
                .withStockLevels(PV.singletonList(new StockLevel()
                        .withUnit(new Unit()
                                .withId(PV.i64)
                                .withName(PV.str))
                        .withQuantity(PV.i32)
                        .withMinimum(PV.i32)
                        .withBatch(PV.str)
                        .withExpires(LocalDate.MIN), null));
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }
}

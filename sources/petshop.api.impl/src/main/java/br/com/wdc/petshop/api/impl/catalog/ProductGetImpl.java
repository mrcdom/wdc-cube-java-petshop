package br.com.wdc.petshop.api.impl.catalog;

import java.text.Collator;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductDetail;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductLevel;
import br.com.wdc.petshop.api.catalog.CatalogStructs;
import br.com.wdc.petshop.api.catalog.ProductGet;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.domain.category.Category;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductRepository;
import br.com.wdc.petshop.domain.product.ProductTag;
import br.com.wdc.petshop.domain.stocklevel.StockLevel;
import br.com.wdc.petshop.domain.stocklevel.StockStatus;
import br.com.wdc.petshop.domain.supplier.Supplier;
import br.com.wdc.petshop.domain.unit.Unit;

/** A product, for any member of the staff: its category and path, its supplier, its stock at each unit. */
public final class ProductGetImpl implements ApiImpl<ProductGet, ProductDetail> {

    @Override
    public ProductDetail run(ProductGet action, ApiContext context) {
        context.requireUser();
        var ambient = PetshopAmbients.of(context);
        var pv = ProjectionValues.INSTANCE;
        var product = action.productId() == null ? null
                : ProductRepository.BEAN.get()
                        .with(ambient)
                        .fetchById(action.productId(), new Product().withId(pv.i64)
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
                                .withMinimum(pv.i32)
                                .withStockLevels(pv.singletonList(new StockLevel().withUnit(new Unit().withId(pv.i64)
                                        .withName(pv.str))
                                        .withQuantity(pv.i32)
                                        .withMinimum(pv.i32)
                                        .withBatch(pv.str)
                                        .withExpires(LocalDate.MIN), null)));
        if (product == null) {
            throw new ApiException(CatalogStructs.Error.PRODUCT_NOT_FOUND);
        }
        var collator = Collator.getInstance(Locale.forLanguageTag(context.language()));
        var categoryId = product.category() == null ? null
                : product.category()
                        .id();
        var levels = product.stockLevels() == null ? List.<StockLevel>of() : product.stockLevels();
        var stock = product.stock() == null ? 0 : product.stock();
        var minimum = product.minimum() == null ? 0 : product.minimum();
        return new ProductDetail(product.id(), text(product.sku()), text(product.ean()), text(product.name()), text(
                product.line()), categoryId,
                product.category() == null ? ""
                        : text(product.category()
                                .name()),
                AuxCategoryTree.read(ambient)
                        .pathOf(categoryId),
                product.tags() == null ? List.of()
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
                        minimum)),
                levels.stream()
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
                        .toList());
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }
}

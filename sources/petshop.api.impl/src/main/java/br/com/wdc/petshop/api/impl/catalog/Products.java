package br.com.wdc.petshop.api.impl.catalog;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.catalog.CatalogStructs;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductFields;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductRow;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.category.Category;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductCriteria;
import br.com.wdc.petshop.domain.product.ProductRepository;
import br.com.wdc.petshop.domain.product.ProductTag;
import br.com.wdc.petshop.domain.stocklevel.StockLevel;
import br.com.wdc.petshop.domain.stocklevel.StockLevelRepository;
import br.com.wdc.petshop.domain.supplier.Supplier;
import br.com.wdc.petshop.domain.supplier.SupplierRepository;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitCriteria;
import br.com.wdc.petshop.domain.unit.UnitRepository;

/**
 * A product's registration as the actions of the subject {@code catalog} read and write it (the TypeScript pet shop's
 * catalog mapping): the fields checked, a new product with its SKU and no stock at every unit, a change of the fields
 * that changed.
 */
final class Products {

    /** The longest name. */
    static final int MAX_NAME = 120;

    /** A new product's minimum at each unit. */
    static final int NEW_MINIMUM = 2;

    private Products() {
    }

    /** What the registration writes: every field, as {@link ProductFields}. */
    record Fields(String name, String ean, Long categoryId, Long supplierId, List<String> tags, Integer price,
            Integer cost, Boolean active) {

        static Fields of(ProductFields fields) {
            return new Fields(fields.name(), fields.ean(), fields.categoryId(), fields.supplierId(), fields.tags(),
                    fields.price(), fields.cost(), fields.active());
        }

        static Fields of(Product product) {
            return new Fields(product.name(), product.ean(), product.category() == null ? null
                    : product.category()
                            .id(),
                    product.supplier() == null ? null
                            : product.supplier()
                                    .id(),
                    product.tags() == null ? List.of()
                            : product.tags()
                                    .stream()
                                    .map(ProductTag::tag)
                                    .toList(),
                    product.price(), product.cost(), product.active());
        }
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

    /** The product's record; {@code PRODUCT_NOT_FOUND} when there is none. */
    static Product find(ProductRepository products, Long productId) {
        var product = productId == null ? null : products.fetchById(productId, recordProjection());
        if (product == null) {
            throw new ApiException(CatalogStructs.Error.PRODUCT_NOT_FOUND);
        }
        return product;
    }

    /** The fields, checked; {@code productId}: the product they belong to, {@code null} for a new one. */
    static Product read(Fields fields, Long productId, PetshopAmbient ambient, Categories categories) {
        var name = fields.name() == null ? "" : fields.name()
                .strip();
        if (name.isEmpty() || name.length() > MAX_NAME) {
            throw new ApiException(CatalogStructs.Error.INVALID_NAME);
        }
        if (!inRange(fields.price()) || !inRange(fields.cost())) {
            throw new ApiException(CatalogStructs.Error.INVALID_PRICE);
        }
        var category = categories.of(fields.categoryId());
        if (category == null) {
            throw new ApiException(CatalogStructs.Error.CATEGORY_MISSING);
        }
        if (categories.all()
                .stream()
                .anyMatch(other -> Objects.equals(categories.parentOf(other), category.id()))) {
            throw new ApiException(CatalogStructs.Error.CATEGORY_NOT_LEAF);
        }
        var ean = fields.ean() == null ? "" : fields.ean()
                .strip();
        if (!ean.isEmpty() && !validEan(ean)) {
            throw new ApiException(CatalogStructs.Error.EAN_INVALID);
        }
        if (!ean.isEmpty() && ProductRepository.BEAN.get()
                .with(ambient)
                .fetch(new ProductCriteria().withEan(ean)
                        .withProjection(new Product().withId(ProjectionValues.INSTANCE.i64)), 0, 10)
                .stream()
                .anyMatch(other -> !other.id()
                        .equals(productId))) {
            throw new ApiException(CatalogStructs.Error.EAN_TAKEN);
        }
        if (fields.supplierId() == null || SupplierRepository.BEAN.get()
                .fetchById(fields.supplierId(), new Supplier().withId(ProjectionValues.INSTANCE.i64)) == null) {
            throw new ApiException(CatalogStructs.Error.SUPPLIER_MISSING);
        }
        var tags = new LinkedHashSet<String>();
        for (var tag : fields.tags() == null ? List.<String>of() : fields.tags()) {
            if (tag == null || !tag.matches("[a-z0-9][a-z0-9_-]{0,31}")) {
                throw new ApiException(CatalogStructs.Error.TAG_INVALID, java.util.Map.of("tag", String.valueOf(tag)));
            }
            tags.add(tag);
        }
        return new Product().withId(productId)
                .withName(name)
                .withEan(ean)
                .withCategory(new Category().withId(category.id()))
                .withSupplier(new Supplier().withId(fields.supplierId()))
                .withTags(tags.stream()
                        .map(tag -> new ProductTag().withTag(tag))
                        .toList())
                .withPrice(fields.price())
                .withCost(fields.cost())
                .withActive(fields.active() == null ? Boolean.TRUE : fields.active());
    }

    /** A new product: its SKU from its key, no stock at every unit; its key. */
    static long insert(Product product, PetshopAmbient ambient) {
        var products = ProductRepository.BEAN.get()
                .with(ambient);
        products.insert(product.withSku(""));
        var id = product.id();
        products.update(new Product().withId(id)
                .withSku("PC-%05d".formatted(id)), new Product().withId(id)
                        .withSku(""),
                new Product().withId(ProjectionValues.INSTANCE.i64)
                        .withSku(ProjectionValues.INSTANCE.str));
        var levels = StockLevelRepository.BEAN.get()
                .with(ambient);
        for (var unit : UnitRepository.BEAN.get()
                .fetch(new UnitCriteria().withProjection(new Unit().withId(ProjectionValues.INSTANCE.i64)), 0, 1000)) {
            levels.insert(new StockLevel().withProduct(new Product().withId(id))
                    .withUnit(new Unit().withId(unit.id()))
                    .withQuantity(0)
                    .withMinimum(NEW_MINIMUM)
                    .withBatch(""));
        }
        return id;
    }

    /** The fields that changed; the SKU stays. */
    static void update(Product current, Product next, PetshopAmbient ambient) {
        ProductRepository.BEAN.get()
                .with(ambient)
                .update(next.withId(current.id())
                        .withSku(current.sku()), current, recordProjection());
    }

    /** The product's row, as the list shows it. */
    static ProductRow rowOf(long productId, PetshopAmbient ambient, Categories categories) {
        var product = ProductRepository.BEAN.get()
                .with(ambient)
                .fetchById(productId, ProductLists.rowProjection());
        return ProductLists.rowOf(product, categories);
    }

    static boolean inRange(Integer cents) {
        return cents != null && cents >= 0 && cents <= CatalogStructs.MAX_PRICE;
    }

    /** An EAN-13 whose check digit holds. */
    static boolean validEan(String ean) {
        if (!ean.matches("\\d{13}")) {
            return false;
        }
        var sum = 0;
        for (var i = 0; i < 12; i++) {
            sum += (ean.charAt(i) - '0') * (i % 2 == 0 ? 1 : 3);
        }
        return (10 - sum % 10) % 10 == ean.charAt(12) - '0';
    }
}

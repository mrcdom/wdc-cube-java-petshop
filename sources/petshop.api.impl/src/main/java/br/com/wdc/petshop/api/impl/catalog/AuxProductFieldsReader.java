package br.com.wdc.petshop.api.impl.catalog;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.BrDocuments;
import br.com.wdc.petshop.api.catalog.CatalogStructs;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductFields;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.category.Category;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductCriteria;
import br.com.wdc.petshop.domain.product.ProductRepository;
import br.com.wdc.petshop.domain.product.ProductTag;
import br.com.wdc.petshop.domain.supplier.Supplier;
import br.com.wdc.petshop.domain.supplier.SupplierRepository;

/**
 * What a product's registration writes, read from what was sent (the TypeScript pet shop's catalog mapping): every
 * field checked, the category a leaf, the EAN no other product's, the supplier there.
 */
final class AuxProductFieldsReader {

    /** The longest name. */
    static final int MAX_NAME = 120;

    private final ProductRepository products;

    private final SupplierRepository suppliers = SupplierRepository.BEAN.get();

    AuxProductFieldsReader(PetshopAmbient ambient) {
        this.products = ProductRepository.BEAN.get()
                .with(ambient);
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

    /** The fields, checked; {@code productId}: the product they belong to, {@code null} for a new one. */
    Product read(Fields fields, Long productId, AuxCategoryTree categories) {
        var name = fields.name() == null ? ""
                : fields.name()
                        .strip();
        if (name.isEmpty() || name.length() > MAX_NAME) {
            throw new ApiException(CatalogStructs.Error.INVALID_NAME);
        }
        if (!inRange(fields.price()) || !inRange(fields.cost())) {
            throw new ApiException(CatalogStructs.Error.INVALID_PRICE);
        }
        var category = leafOf(fields, categories);
        var ean = eanOf(fields, productId);
        if (fields.supplierId() == null || this.suppliers.fetchById(fields.supplierId(),
                new Supplier().withId(ProjectionValues.INSTANCE.i64)) == null) {
            throw new ApiException(CatalogStructs.Error.SUPPLIER_MISSING);
        }
        var tags = tagsOf(fields);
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

    /** The category: one there is, with no children. */
    private static Category leafOf(Fields fields, AuxCategoryTree categories) {
        var category = categories.of(fields.categoryId());
        if (category == null) {
            throw new ApiException(CatalogStructs.Error.CATEGORY_MISSING);
        }
        if (categories.all()
                .stream()
                .anyMatch(other -> Objects.equals(categories.parentOf(other), category.id()))) {
            throw new ApiException(CatalogStructs.Error.CATEGORY_NOT_LEAF);
        }
        return category;
    }

    /** The EAN-13, stripped: valid, and no other product's; empty for none. */
    private String eanOf(Fields fields, Long productId) {
        var ean = fields.ean() == null ? ""
                : fields.ean()
                        .strip();
        if (ean.isEmpty()) {
            return ean;
        }
        if (!BrDocuments.validEan13(ean)) {
            throw new ApiException(CatalogStructs.Error.EAN_INVALID);
        }
        if (this.products.fetch(new ProductCriteria().withEan(ean)
                .withProjection(new Product().withId(ProjectionValues.INSTANCE.i64)), 0, 10)
                .stream()
                .anyMatch(other -> !other.id()
                        .equals(productId))) {
            throw new ApiException(CatalogStructs.Error.EAN_TAKEN);
        }
        return ean;
    }

    /** The tags, each a lowercase code, each once, in their order. */
    private static Set<String> tagsOf(Fields fields) {
        var tags = new LinkedHashSet<String>();
        for (var tag : fields.tags() == null ? List.<String>of() : fields.tags()) {
            if (tag == null || !tag.matches("[a-z0-9][a-z0-9_-]{0,31}")) {
                throw new ApiException(CatalogStructs.Error.TAG_INVALID, java.util.Map.of("tag", String.valueOf(tag)));
            }
            tags.add(tag);
        }
        return tags;
    }

    static boolean inRange(Integer cents) {
        return cents != null && cents >= 0 && cents <= CatalogStructs.MAX_PRICE;
    }
}

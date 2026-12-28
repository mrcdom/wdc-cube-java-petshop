package br.com.wdc.petshop.api.impl.catalog;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.category.Category;
import br.com.wdc.petshop.domain.category.CategoryAttribute;
import br.com.wdc.petshop.domain.category.CategoryCriteria;
import br.com.wdc.petshop.domain.category.CategoryRelation;
import br.com.wdc.petshop.domain.category.CategoryRelationKind;
import br.com.wdc.petshop.domain.category.CategoryRepository;

/**
 * The categories' tree, read whole (a few dozen; the repositories' cap guards it): each one's parent and name in the
 * request's language, its products (its own) and the relations. Shared on purpose: the stock's actions and the
 * reports' trees read the catalog by it.
 */
public final class AuxCategoryTree {

    /** The deepest a tree goes: a guard against a cycle. */
    static final int DEEPEST = 10;

    private final Map<Long, Category> byId = new HashMap<>();

    private final List<Category> all;

    private AuxCategoryTree(List<Category> all) {
        this.all = all;
        all.forEach(category -> this.byId.put(category.id(), category));
    }

    /** Every category, with its attributes, relations and own products. */
    public static AuxCategoryTree read(PetshopAmbient ambient) {
        var pv = ProjectionValues.INSTANCE;
        return new AuxCategoryTree(CategoryRepository.BEAN.get()
                .with(ambient)
                .fetch(new CategoryCriteria().withProjection(new Category().withId(pv.i64)
                        .withParent(new Category().withId(pv.i64))
                        .withName(pv.str)
                        .withAttributes(pv.singletonList(new CategoryAttribute().withName(pv.str), null))
                        .withRelations(pv.singletonList(new CategoryRelation().withKind(CategoryRelationKind.IS_A)
                                .withTarget(new Category().withId(pv.i64)), null))
                        .withProductCount(pv.i32)), 0, 0));
    }

    public List<Category> all() {
        return this.all;
    }

    public Category of(Long categoryId) {
        return categoryId == null ? null : this.byId.get(categoryId);
    }

    public Long parentOf(Category category) {
        return category.parent() == null ? null
                : category.parent()
                        .id();
    }

    /** The names from the root to the category. */
    public List<String> pathOf(Long categoryId) {
        var path = new ArrayList<String>();
        for (var category = of(categoryId); category != null && path.size() < DEEPEST; category = of(parentOf(
                category))) {
            path.add(0, category.name() == null ? "" : category.name());
        }
        return List.copyOf(path);
    }

    /** The category and its descendants. */
    public Set<Long> withDescendants(long categoryId) {
        var out = new HashSet<Long>();
        for (var category : this.all) {
            var depth = 0;
            for (var at = category; at != null && depth < DEEPEST; at = of(parentOf(at)), depth++) {
                if (at.id() == categoryId) {
                    out.add(category.id());
                    break;
                }
            }
        }
        return out;
    }

    /** Each category's products and its descendants'. */
    public Map<Long, Integer> productCounts() {
        var counts = new HashMap<Long, Integer>();
        for (var category : this.all) {
            var own = category.productCount() == null ? 0 : category.productCount();
            var depth = 0;
            for (var at = category; at != null && depth < DEEPEST; at = of(parentOf(at)), depth++) {
                counts.merge(at.id(), own, Integer::sum);
            }
        }
        return counts;
    }
}

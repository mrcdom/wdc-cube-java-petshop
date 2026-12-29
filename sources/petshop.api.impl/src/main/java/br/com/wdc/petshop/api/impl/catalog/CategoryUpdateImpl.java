package br.com.wdc.petshop.api.impl.catalog;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.catalog.CatalogStructs;
import br.com.wdc.petshop.api.catalog.CatalogStructs.CategoryFields;
import br.com.wdc.petshop.api.catalog.CatalogStructs.CategoryRow;
import br.com.wdc.petshop.api.catalog.CategoryQuery;
import br.com.wdc.petshop.api.catalog.CategoryUpdate;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.domain.category.Category;
import br.com.wdc.petshop.domain.category.CategoryAttribute;
import br.com.wdc.petshop.domain.category.CategoryCriteria;
import br.com.wdc.petshop.domain.category.CategoryRelation;
import br.com.wdc.petshop.domain.category.CategoryRelationKind;

/**
 * Saves the whole category model, as the TypeScript pet shop does: each category's name (1 to 60, in the request's
 * language), attributes and relations checked; the keys once; the parents and the relations' targets in the model; no
 * cycle; no category with products left out. The new ones are written parents first, then every one's fields and
 * relations, then the ones left out go, the deepest first.
 */
public final class CategoryUpdateImpl implements ApiCall<CategoryUpdate, List<CategoryRow>> {

    /** The longest name. */
    static final int MAX_NAME = 60;

    private final ApiContext context;

    private final Repos repos;

    CategoryUpdateImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public List<CategoryRow> run(CategoryUpdate action) {
        this.context.requireRole(CategoryUpdate.ROLES);
        var model = action.model() == null || action.model()
                .categories() == null ? List.<CategoryFields>of()
                        : action.model()
                                .categories();
        var byId = check(model);
        var before = AuxCategoryTree.read(this.repos);
        requireUnusedGone(before, byId);
        insertNew(model, byId, before);
        updateAll(model);
        deleteGone(before, byId);
        return inModelOrder(model, new CategoryQueryImpl(this.context).run(new CategoryQuery()));
    }

    /** A category left out of the model has no products: they would be left with none. */
    private static void requireUnusedGone(AuxCategoryTree before, Map<Long, CategoryFields> byId) {
        for (var category : before.all()) {
            if (!byId.containsKey(category.id()) && category.productCount() != null && category.productCount() > 0) {
                throw new ApiException(CatalogStructs.Error.CATEGORY_IN_USE, Map.of("id", String.valueOf(category
                        .id())));
            }
        }
    }

    /** The new ones, parents first, with no relations yet: their targets may be new too. */
    private void insertNew(List<CategoryFields> model, Map<Long, CategoryFields> byId, AuxCategoryTree before) {
        var depth = new HashMap<Long, Integer>();
        model.forEach(fields -> depth.put(fields.id(), depthOf(fields.id(), byId)));
        var repository = this.repos.categories();
        model.stream()
                .filter(fields -> before.of(fields.id()) == null)
                .sorted(Comparator.comparingInt(fields -> depth.get(fields.id())))
                .forEach(fields -> repository.insert(new Category()
                        .withId(fields.id())
                        .withParent(fields.parentId() == null ? null : new Category().withId(fields.parentId()))
                        .withName(fields.name()
                                .strip())
                        .withAttributes(List.of())
                        .withRelations(List.of())));
    }

    /**
     * Every category of the model as it says, against every one as it is now (the new ones included), read in one
     * query: the tree is bounded by its nature.
     */
    private void updateAll(List<CategoryFields> model) {
        var repository = this.repos.categories();
        var projection = projection();
        var current = new HashMap<Long, Category>();
        repository.fetch(new CategoryCriteria().withProjection(projection))
                .forEach(category -> current.put(category.id(), category));
        for (var fields : model) {
            repository.update(beanOf(fields), current.get(fields.id()), projection);
        }
    }

    /** The ones left out, the deepest first: a child before its parent. */
    private void deleteGone(AuxCategoryTree before, Map<Long, CategoryFields> byId) {
        var repository = this.repos.categories();
        before.all()
                .stream()
                .filter(category -> !byId.containsKey(category.id()))
                .sorted(Comparator.comparingInt((Category category) -> before.pathOf(category.id())
                        .size())
                        .reversed())
                .forEach(category -> repository.delete(new CategoryCriteria().withCategoryId(category.id())));
    }

    /** The categories saved, in the model's order. */
    private static List<CategoryRow> inModelOrder(List<CategoryFields> model, List<CategoryRow> saved) {
        var order = new HashMap<Long, Integer>();
        for (var i = 0; i < model.size(); i++) {
            order.put(model.get(i)
                    .id(), i);
        }
        return saved.stream()
                .filter(row -> order.containsKey(row.id()))
                .sorted(Comparator.comparingInt(row -> order.get(row.id())))
                .toList();
    }

    /** The model checked: its categories by key. */
    static Map<Long, CategoryFields> check(List<CategoryFields> model) {
        var byId = new HashMap<Long, CategoryFields>();
        for (var fields : model) {
            requireValid(fields);
            if (byId.put(fields.id(), fields) != null) {
                throw new ApiException(CatalogStructs.Error.CATEGORY_IDS_REPEATED);
            }
        }
        for (var fields : model) {
            requireLinked(fields, byId);
        }
        return byId;
    }

    /** A category on its own: a key, a name of up to {@value #MAX_NAME} letters, each relation of a kind. */
    private static void requireValid(CategoryFields fields) {
        var name = fields == null || fields.name() == null ? ""
                : fields.name()
                        .strip();
        if (fields == null || fields.id() == null || fields.id() < 1 || name.isEmpty() || name.length() > MAX_NAME) {
            throw new ApiException(CatalogStructs.Error.INVALID_CATEGORY);
        }
        if (relationsOf(fields).stream()
                .anyMatch(relation -> relation == null || relation.kind() == null)) {
            throw new ApiException(CatalogStructs.Error.INVALID_CATEGORY);
        }
    }

    /**
     * A category among the others: its parent and its relations' targets are in the model, and no parent is its own.
     */
    private static void requireLinked(CategoryFields fields, Map<Long, CategoryFields> byId) {
        if (fields.parentId() != null && !byId.containsKey(fields.parentId())) {
            throw new ApiException(CatalogStructs.Error.PARENT_MISSING, Map.of("id", String.valueOf(fields
                    .parentId())));
        }
        for (var relation : relationsOf(fields)) {
            if (!byId.containsKey(relation.targetId())) {
                throw new ApiException(CatalogStructs.Error.RELATION_MISSING, Map.of("id", String.valueOf(relation
                        .targetId())));
            }
        }
        var seen = new HashSet<Long>();
        for (var at = fields.id(); at != null; at = byId.get(at)
                .parentId()) {
            if (!seen.add(at)) {
                throw new ApiException(CatalogStructs.Error.CYCLE, Map.of("name", fields.name()
                        .strip()));
            }
        }
    }

    private static List<CatalogStructs.Relation> relationsOf(CategoryFields fields) {
        return fields.relations() == null ? List.of() : fields.relations();
    }

    private static int depthOf(Long id, Map<Long, CategoryFields> byId) {
        var depth = 0;
        for (var at = byId.get(id); at != null && at.parentId() != null; at = byId.get(at.parentId())) {
            depth++;
        }
        return depth;
    }

    private static Category projection() {
        return new Category()
                .withId(PV.i64)
                .withParent(new Category().withId(PV.i64))
                .withName(PV.str)
                .withAttributes(PV.singletonList(new CategoryAttribute().withName(PV.str), null))
                .withRelations(PV.singletonList(new CategoryRelation()
                        .withKind(CategoryRelationKind.IS_A)
                        .withTarget(new Category().withId(PV.i64)), null));
    }

    private static Category beanOf(CategoryFields fields) {
        var attributes = new ArrayList<CategoryAttribute>();
        for (var name : fields.attributes() == null ? List.<String>of() : fields.attributes()) {
            if (name != null && !name.isBlank()) {
                attributes.add(new CategoryAttribute().withName(name.strip()));
            }
        }
        return new Category()
                .withId(fields.id())
                .withParent(fields.parentId() == null ? null : new Category().withId(fields.parentId()))
                .withName(fields.name()
                        .strip())
                .withAttributes(List.copyOf(attributes))
                .withRelations((fields.relations() == null ? List.<CatalogStructs.Relation>of() : fields.relations())
                        .stream()
                        .filter(Objects::nonNull)
                        .map(relation -> new CategoryRelation()
                                .withKind(Codes.as(CategoryRelationKind.class, relation.kind()))
                                .withTarget(new Category().withId(relation.targetId())))
                        .toList());
    }
}

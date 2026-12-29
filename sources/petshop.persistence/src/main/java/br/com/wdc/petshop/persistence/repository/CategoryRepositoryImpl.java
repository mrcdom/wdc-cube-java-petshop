package br.com.wdc.petshop.persistence.repository;

import static br.com.wdc.petshop.persistence.scheme.Sequences.SQ_CATEGORY;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_CATEGORY;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_CATEGORY_ATTRIBUTE;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_CATEGORY_RELATION;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_PRODUCT;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.SortField;
import org.jooq.impl.DSL;

import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.framework.domain.repository.RowCap;
import br.com.wdc.framework.jooq.CriterionTranslator;
import br.com.wdc.framework.jooq.JsonChildQueryBuilder;
import br.com.wdc.framework.jooq.JsonQuery;
import br.com.wdc.framework.jooq.JsonQueryBuilder;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.category.Category;
import br.com.wdc.petshop.domain.category.CategoryAttribute;
import br.com.wdc.petshop.domain.category.CategoryCriteria;
import br.com.wdc.petshop.domain.category.CategoryRelation;
import br.com.wdc.petshop.domain.category.CategoryRelationKind;
import br.com.wdc.petshop.domain.category.CategoryRepository;
import br.com.wdc.petshop.persistence.scheme.tables.EnCategory;
import br.com.wdc.petshop.persistence.scheme.tables.EnCategoryAttribute;
import br.com.wdc.petshop.persistence.scheme.tables.EnCategoryRelation;

/**
 * The categories over jOOQ: the name and the attributes' names translated; the attributes and the relations owned child
 * lists; by key.
 */
public class CategoryRepositoryImpl extends AmbientRepositoryImpl implements CategoryRepository {

    static TranslatedColumns nameOf(EnCategory t) {
        return new TranslatedColumns(t.NAME, t.NAME_PT, t.NAME_IT);
    }

    static TranslatedColumns attributeNameOf(EnCategoryAttribute t) {
        return new TranslatedColumns(t.NAME, t.NAME_PT, t.NAME_IT);
    }

    // @formatter:off
    /** A category's attributes, in order. */
    static final JsonQuery<CategoryAttribute, EnCategoryAttribute> ATTRIBUTES = new JsonQueryBuilder<CategoryAttribute, EnCategoryAttribute>()
            .setAlias("cat")
            .setBeanFactory(CategoryAttribute::new)
            .setTableFactory(EN_CATEGORY_ATTRIBUTE::as)
            .setDSLContextSupplier(CategoryRepositoryImpl::dsl)
            .setOrdering((t, _) -> List.of(t.POSITION.asc()))
            .addI32("position", a -> a.position(), (a, v) -> a.withPosition(v), t -> t.POSITION)
            .addStr("name",     a -> a.name(),     (a, v) -> a.withName(v),     (t, ctx) -> attributeNameOf(t).read(ctx))
            .build();

    /** A category's relations, in order. */
    static final JsonQuery<CategoryRelation, EnCategoryRelation> RELATIONS = new JsonQueryBuilder<CategoryRelation, EnCategoryRelation>()
            .setAlias("crl")
            .setBeanFactory(CategoryRelation::new)
            .setTableFactory(EN_CATEGORY_RELATION::as)
            .setDSLContextSupplier(CategoryRepositoryImpl::dsl)
            .setOrdering((t, _) -> List.of(t.POSITION.asc()))
            .addI32("position", r -> r.position(), (r, v) -> r.withPosition(v), t -> t.POSITION)
            .addEnm("kind",     r -> r.kind(),     (r, v) -> r.withKind(v),     CategoryRelationKind.class, CategoryRelationKind::valueOf, t -> t.KIND)
            .lazy(qb -> qb
                    .addBeanField("target", r -> r.target(), (r, v) -> r.withTarget(v), CategoryRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().TARGET_ID))
                                    .and(CategoryRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.TARGET_ID)))
            .build();

    public static final JsonQuery<Category, EnCategory> QUERY = new JsonQueryBuilder<Category, EnCategory>()
            .setAlias("ca")
            .setBeanFactory(Category::new)
            .setTableFactory(EN_CATEGORY::as)
            .setDSLContextSupplier(CategoryRepositoryImpl::dsl)
            .setOrdering(CategoryRepositoryImpl::orderingOf)
            .addI64("id",           c -> c.id(),           (c, v) -> c.withId(v),           t -> t.ID)
            .addStr("name",         c -> c.name(),         (c, v) -> c.withName(v),         (t, ctx) -> nameOf(t).read(ctx))
            // derived, read-only
            .addI32("productCount", c -> c.productCount(), (c, v) -> c.withProductCount(v), t -> productCountOf(t))
            .lazy(qb -> qb
                    .addBeanField("parent", c -> c.parent(), (c, v) -> c.withParent(v), CategoryRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().PARENT_ID))
                                    .and(CategoryRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.PARENT_ID))
                    .addBeanListField("attributes", c -> c.attributes(), (c, v) -> c.withAttributes(v), ATTRIBUTES,
                            cq -> cq.where()
                                    .and(cq.getChildTable().CATEGORY_ID.eq(cq.getSuperTable().ID)))
                    .addBeanListField("relations", c -> c.relations(), (c, v) -> c.withRelations(v), RELATIONS,
                            cq -> cq.where()
                                    .and(cq.getChildTable().CATEGORY_ID.eq(cq.getSuperTable().ID)))
                    .addBeanListField("children", c -> c.children(), (c, v) -> c.withChildren(v), CategoryRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().PARENT_ID.eq(cq.getSuperTable().ID))
                                    .and(CategoryRepositoryImpl.applyConditions(cq))))
            .build();
    // @formatter:on

    private static final OwnedChildren<org.jooq.Record> OWNED_RELATIONS = new OwnedChildren<>(EN_CATEGORY_RELATION,
            EN_CATEGORY_RELATION.CATEGORY_ID, EN_CATEGORY_RELATION.POSITION);

    /** How many products the category in row {@code t} has (its own). */
    static Field<Integer> productCountOf(EnCategory t) {
        var p = EN_PRODUCT.as("category_count_p");
        return DSL.field(DSL.selectCount()
                .from(p)
                .where(p.CATEGORY_ID.eq(t.ID)));
    }

    public static List<SortField<?>> orderingOf(EnCategory t, Object criteria) {
        return List.of(t.ID.asc());
    }

    public static Condition applyConditions(JsonChildQueryBuilder<?, EnCategory> cq) {
        if (cq.getCriteria() instanceof CategoryCriteria criteria) {
            return new ApplyConditions(cq.getChildTable()).apply(criteria);
        }
        return DSL.noCondition();
    }

    public CategoryRepositoryImpl() {
        this(null);
    }

    private CategoryRepositoryImpl(PetshopAmbient ambient) {
        super(ambient);
    }

    @Override
    public CategoryRepository with(PetshopAmbient ambient) {
        return new CategoryRepositoryImpl(ambient);
    }

    @Override
    public int count(CategoryCriteria criteria) {
        return dsl().selectCount()
                .from(EN_CATEGORY)
                .where(new ApplyConditions(EN_CATEGORY).apply(criteria))
                .fetchOne()
                .value1();
    }

    @Override
    public List<Category> fetch(CategoryCriteria criteria, int offset, int limit) {
        var queryLimit = RowCap.queryLimit(offset, limit);
        var projection = criteria != null && criteria.projection() != null ? criteria.projection() : newProjection();
        return RowCap.fetched(limit, QUERY.withAmbient(ambient())
                .fetchToList(projection, (t, q, _) -> {
                    var step = q.where(new ApplyConditions(t).apply(criteria));
                    step.orderBy(orderingOf(t, criteria));
                    step.limit(queryLimit);
                    if (offset > 0) {
                        step.offset(offset);
                    }
                }));
    }

    @Override
    public boolean insert(Category category) {
        var dsl = dsl();
        if (category.id() == null) {
            category.withId(dsl.nextval(SQ_CATEGORY));
        }
        var inserted = dsl.insertInto(EN_CATEGORY)
                .set(EN_CATEGORY.ID, category.id())
                .set(EN_CATEGORY.PARENT_ID, parentIdOf(category))
                .set(nameOf(EN_CATEGORY).write(category.name(), true, ambient()))
                .execute() > 0;
        if (inserted) {
            writeAttributes(dsl, category.id(), category.attributes(), true);
            OWNED_RELATIONS.insert(dsl, category.id(), category.relations(), CategoryRepositoryImpl::relationRow);
        }
        return inserted;
    }

    @Override
    public boolean update(Category newBean, Category oldBean, Category projection) {
        if (newBean == null) {
            throw new InvalidRequestException("update of Category without the new state");
        }
        var id = requireKey(newBean.id(), "update of Category");
        if (projection == null) {
            projection = newProjection();
            if (oldBean == null) {
                oldBean = new Category();
            }
        }
        var dsl = dsl();
        var step = dsl.update(EN_CATEGORY)
                .set(EN_CATEGORY.ID, id);
        var changes = false;
        if (Repository.changed(newBean, oldBean, projection, CategoryRepositoryImpl::parentIdOf)) {
            step.set(EN_CATEGORY.PARENT_ID, parentIdOf(newBean));
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Category::name)) {
            step.set(nameOf(EN_CATEGORY).write(newBean.name(), false, ambient()));
            changes = true;
        }
        var updated = changes && step.where(EN_CATEGORY.ID.eq(id))
                .execute() > 0;
        if (projection.attributes() != null && !Objects.equals(attributeNamesOf(newBean), attributeNamesOf(oldBean))) {
            writeAttributes(dsl, id, newBean.attributes(), false);
            updated = true;
        }
        if (projection.relations() != null && !Objects.equals(relationsOf(newBean), relationsOf(oldBean))) {
            OWNED_RELATIONS.replace(dsl, id, newBean.relations(), CategoryRepositoryImpl::relationRow);
            updated = true;
        }
        return updated;
    }

    /** Needs a criterion; keeps a category that still has products or children. */
    @Override
    public int delete(CategoryCriteria criteria) {
        requireFilter("Category", criteria);
        var dsl = dsl();
        var where = new ApplyConditions(EN_CATEGORY).apply(criteria);
        var p = EN_PRODUCT.as("used_p");
        var child = EN_CATEGORY.as("used_c");
        if (dsl.fetchExists(DSL.selectOne()
                .from(EN_CATEGORY)
                .where(where, DSL.exists(DSL.selectOne()
                        .from(p)
                        .where(p.CATEGORY_ID.eq(EN_CATEGORY.ID)))
                        .or(DSL.exists(DSL.selectOne()
                                .from(child)
                                .where(child.PARENT_ID.eq(EN_CATEGORY.ID))))))) {
            throw new InvalidRequestException("delete of Category with products or children");
        }
        var ids = DSL.select(EN_CATEGORY.ID)
                .from(EN_CATEGORY)
                .where(where);
        dsl.deleteFrom(EN_CATEGORY_ATTRIBUTE)
                .where(EN_CATEGORY_ATTRIBUTE.CATEGORY_ID.in(ids))
                .execute();
        OWNED_RELATIONS.deleteOf(dsl, ids);
        dsl.deleteFrom(EN_CATEGORY_RELATION)
                .where(EN_CATEGORY_RELATION.TARGET_ID.in(ids))
                .execute();
        return dsl.deleteFrom(EN_CATEGORY)
                .where(where)
                .execute();
    }

    // :: The attributes: a list whose names are translated

    /**
     * Writes the attributes' names in the ambient's language (pet shop D29): position by position, the existing rows
     * get the language's column, the new ones the default too; the rows past the list are deleted (in every language).
     */
    private void writeAttributes(DSLContext dsl, long categoryId, List<CategoryAttribute> attributes,
            boolean inserting) {
        var names = attributes == null ? List.<String>of() : attributes.stream()
                .map(CategoryAttribute::name)
                .toList();
        var columns = attributeNameOf(EN_CATEGORY_ATTRIBUTE);
        var existing = inserting ? 0 : dsl.fetchCount(EN_CATEGORY_ATTRIBUTE, EN_CATEGORY_ATTRIBUTE.CATEGORY_ID.eq(
                categoryId));
        for (var i = 0; i < names.size(); i++) {
            var position = i + 1;
            if (position <= existing) {
                dsl.update(EN_CATEGORY_ATTRIBUTE)
                        .set(columns.write(names.get(i), false, ambient()))
                        .where(EN_CATEGORY_ATTRIBUTE.CATEGORY_ID.eq(categoryId), EN_CATEGORY_ATTRIBUTE.POSITION.eq(
                                position))
                        .execute();
            } else {
                dsl.insertInto(EN_CATEGORY_ATTRIBUTE)
                        .set(EN_CATEGORY_ATTRIBUTE.CATEGORY_ID, categoryId)
                        .set(EN_CATEGORY_ATTRIBUTE.POSITION, position)
                        .set(columns.write(names.get(i), true, ambient()))
                        .execute();
            }
        }
        if (existing > names.size()) {
            dsl.deleteFrom(EN_CATEGORY_ATTRIBUTE)
                    .where(EN_CATEGORY_ATTRIBUTE.CATEGORY_ID.eq(categoryId), EN_CATEGORY_ATTRIBUTE.POSITION.gt(names
                            .size()))
                    .execute();
        }
    }

    private static List<String> attributeNamesOf(Category category) {
        return category.attributes() == null ? null : category.attributes()
                .stream()
                .map(CategoryAttribute::name)
                .toList();
    }

    private static Map<Field<?>, Object> relationRow(CategoryRelation relation, Integer position) {
        return Map.of(EN_CATEGORY_RELATION.KIND, relation.kind()
                .name(), EN_CATEGORY_RELATION.TARGET_ID, relation.target()
                        .id());
    }

    private static List<String> relationsOf(Category category) {
        return category.relations() == null ? null : category.relations()
                .stream()
                .map(r -> r.kind() + ":" + idOf(r.target()))
                .toList();
    }

    private static Long parentIdOf(Category category) {
        return category.parent() == null ? null : category.parent()
                .id();
    }

    static final class ApplyConditions {

        private final EnCategory t;

        ApplyConditions(EnCategory t) {
            this.t = t;
        }

        Condition apply(CategoryCriteria criteria) {
            if (criteria == null) {
                return DSL.noCondition();
            }
            return CriterionTranslator.and(Arrays.asList(
                    CriterionTranslator.translate(this.t.ID, criteria.categoryId()),
                    CriterionTranslator.translate(this.t.PARENT_ID, criteria.parentId()),
                    CriterionTranslator.anyOf(criteria.anyOf(), this::apply)));
        }
    }

    private static Long idOf(Category category) {
        return category == null ? null : category.id();
    }
}

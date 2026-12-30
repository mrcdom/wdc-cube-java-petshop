package br.com.wdc.petshop.persistence.repository;

import static br.com.wdc.petshop.persistence.scheme.Sequences.SQ_PRODUCT;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_CATEGORY;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_PRODUCT;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_PRODUCT_TAG;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_STOCK_LEVEL;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_SUPPLIER;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.jooq.Condition;
import org.jooq.Field;
import org.jooq.SortField;
import org.jooq.impl.DSL;

import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.pagination.Counted;
import br.com.wdc.framework.domain.repository.DistinctValues;
import br.com.wdc.framework.domain.repository.RowCap;
import br.com.wdc.framework.jooq.ChangedColumns;
import br.com.wdc.framework.jooq.CriterionTranslator;
import br.com.wdc.framework.jooq.JsonChildQueryBuilder;
import br.com.wdc.framework.jooq.JsonQuery;
import br.com.wdc.framework.jooq.JsonQueryBuilder;
import br.com.wdc.framework.jooq.NewColumns;
import br.com.wdc.framework.jooq.QueryContext;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.category.Category;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductCriteria;
import br.com.wdc.petshop.domain.product.ProductRepository;
import br.com.wdc.petshop.domain.product.ProductTag;
import br.com.wdc.petshop.domain.stocklevel.StockStatus;
import br.com.wdc.petshop.domain.supplier.Supplier;
import br.com.wdc.petshop.persistence.scheme.tables.EnProduct;
import br.com.wdc.petshop.persistence.scheme.tables.EnProductTag;

/**
 * The products over jOOQ: the name and the line translated; the tags an owned child list; the derived stock of the
 * ambient's stock unit (its level, by key: none counts as 0) or of every unit (the sums the levels' writes keep on the
 * product).
 */
public class ProductRepositoryImpl extends AmbientRepositoryImpl implements ProductRepository {

    static TranslatedColumns nameOf(EnProduct t) {
        return new TranslatedColumns(t.NAME, t.NAME_PT, t.NAME_IT);
    }

    static TranslatedColumns lineOf(EnProduct t) {
        return new TranslatedColumns(t.LINE, t.LINE_PT, t.LINE_IT);
    }

    // @formatter:off
    /** A product's tags, in order. */
    static final JsonQuery<ProductTag, EnProductTag> TAGS = new JsonQueryBuilder<ProductTag, EnProductTag>()
            .setAlias("ptg")
            .setBeanFactory(ProductTag::new)
            .setTableFactory(EN_PRODUCT_TAG::as)
            .setDSLContextSupplier(ProductRepositoryImpl::dsl)
            .setOrdering((t, _) -> List.of(t.POSITION.asc()))
            .addI32("position", g -> g.position(), (g, v) -> g.withPosition(v), t -> t.POSITION)
            .addStr("tag",      g -> g.tag(),      (g, v) -> g.withTag(v),      t -> t.TAG)
            .build();

    public static final JsonQuery<Product, EnProduct> QUERY = new JsonQueryBuilder<Product, EnProduct>()
            .setAlias("pr")
            .setBeanFactory(Product::new)
            .setTableFactory(EN_PRODUCT::as)
            .setDSLContextSupplier(ProductRepositoryImpl::dsl)
            .setOrdering(ProductRepositoryImpl::orderingOf)
            .addI64("id",      p -> p.id(),      (p, v) -> p.withId(v),      t -> t.ID)
            .addStr("sku",     p -> p.sku(),     (p, v) -> p.withSku(v),     t -> t.SKU)
            .addStr("ean",     p -> p.ean(),     (p, v) -> p.withEan(v),     t -> t.EAN)
            .addStr("name",    p -> p.name(),    (p, v) -> p.withName(v),    (t, ctx) -> nameOf(t).read(ctx))
            .addStr("line",    p -> p.line(),    (p, v) -> p.withLine(v),    (t, ctx) -> lineOf(t).read(ctx))
            .addI32("price",   p -> p.price(),   (p, v) -> p.withPrice(v),   t -> t.PRICE)
            .addI32("cost",    p -> p.cost(),    (p, v) -> p.withCost(v),    t -> t.COST)
            .addBit("active",  p -> p.active(),  (p, v) -> p.withActive(v),  t -> t.ACTIVE)
            // derived, read-only: of the ambient's stock unit, or of every unit
            .addI32("stock",   p -> p.stock(),   (p, v) -> p.withStock(v),   (t, ctx) -> stockOf(t, ctx))
            .addI32("minimum", p -> p.minimum(), (p, v) -> p.withMinimum(v), (t, ctx) -> minimumOf(t, ctx))
            .lazy(qb -> qb
                    .addBeanField("category", p -> p.category(), (p, v) -> p.withCategory(v), CategoryRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().CATEGORY_ID))
                                    .and(CategoryRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.CATEGORY_ID))
                    .addBeanField("supplier", p -> p.supplier(), (p, v) -> p.withSupplier(v), SupplierRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().SUPPLIER_ID))
                                    .and(SupplierRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.SUPPLIER_ID))
                    .addBeanListField("tags", p -> p.tags(), (p, v) -> p.withTags(v), TAGS,
                            cq -> cq.where()
                                    .and(cq.getChildTable().PRODUCT_ID.eq(cq.getSuperTable().ID)))
                    .addBeanListField("stockLevels", p -> p.stockLevels(), (p, v) -> p.withStockLevels(v), StockLevelRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().PRODUCT_ID.eq(cq.getSuperTable().ID))
                                    .and(StockLevelRepositoryImpl.applyConditions(cq))))
            .build();
    // @formatter:on

    private static final OwnedChildren<org.jooq.Record> OWNED_TAGS = new OwnedChildren<>(EN_PRODUCT_TAG,
            EN_PRODUCT_TAG.PRODUCT_ID, EN_PRODUCT_TAG.POSITION);

    // :: The derived stock

    private static Long stockUnitOf(QueryContext ctx) {
        return ctx.ambient(PetshopAmbient.class)
                .stockUnitId();
    }

    /** The level's column in {@code unitId}, by key; 0 without one. */
    private static Field<Integer> levelOf(EnProduct t, Long unitId, boolean minimum) {
        var l = EN_STOCK_LEVEL.as("unit_level");
        return DSL.coalesce(DSL.field(DSL.select(minimum ? l.MINIMUM : l.QUANTITY)
                .from(l)
                .where(l.PRODUCT_ID.eq(t.ID), l.UNIT_ID.eq(unitId))), DSL.inline(0));
    }

    /** The product's stock: of the ambient's stock unit, or the sum of every unit's. */
    static Field<Integer> stockOf(EnProduct t, QueryContext ctx) {
        var unitId = stockUnitOf(ctx);
        return unitId == null ? t.STOCK_TOTAL : levelOf(t, unitId, false);
    }

    /** The product's minimum: likewise. */
    static Field<Integer> minimumOf(EnProduct t, QueryContext ctx) {
        var unitId = stockUnitOf(ctx);
        return unitId == null ? t.MINIMUM_TOTAL : levelOf(t, unitId, true);
    }

    /** The stock's status ({@link StockStatus#of}, in SQL). */
    static Field<String> stockStatusOf(EnProduct t, QueryContext ctx) {
        var quantity = stockOf(t, ctx);
        return DSL.when(quantity.le(0), DSL.inline(StockStatus.OUT_OF_STOCK.name()))
                .when(quantity.lt(minimumOf(t, ctx)), DSL.inline(StockStatus.LOW.name()))
                .otherwise(DSL.inline(StockStatus.OK.name()));
    }

    /** The name of the product's category, in the ambient's language. */
    static Field<String> categoryNameOf(EnProduct t, QueryContext ctx) {
        var c = EN_CATEGORY.as("order_c");
        return DSL.field(DSL.select(CategoryRepositoryImpl.nameOf(c)
                .read(ctx))
                .from(c)
                .where(c.ID.eq(t.CATEGORY_ID)));
    }

    /** The name of the product's supplier. */
    static Field<String> supplierNameOf(EnProduct t) {
        var s = EN_SUPPLIER.as("order_s");
        return DSL.field(DSL.select(s.NAME)
                .from(s)
                .where(s.ID.eq(t.SUPPLIER_ID)));
    }

    /** The terms asked for, the tie broken by the key; by key when none is. */
    public static List<SortField<?>> orderingOf(EnProduct t, Object criteria, QueryContext ctx) {
        var fields = new ArrayList<SortField<?>>();
        if (criteria instanceof ProductCriteria productCriteria) {
            for (var term : productCriteria.orderBy()) {
                var descending = term.descending();
                fields.addAll(switch (term.field()) {
                case ID -> TextOrder.plain(t.ID, descending);
                case SKU -> TextOrder.plain(t.SKU, descending);
                case NAME -> TextOrder.of(nameOf(t).read(ctx), ctx.ambient(PetshopAmbient.class), descending);
                case CATEGORY_NAME -> TextOrder.of(categoryNameOf(t, ctx), ctx.ambient(PetshopAmbient.class),
                        descending);
                case SUPPLIER_NAME -> TextOrder.of(supplierNameOf(t), ctx.ambient(PetshopAmbient.class), descending);
                case PRICE -> TextOrder.plain(t.PRICE, descending);
                case COST -> TextOrder.plain(t.COST, descending);
                case STOCK -> TextOrder.plain(stockOf(t, ctx), descending);
                case ACTIVE -> TextOrder.plain(t.ACTIVE, descending);
                });
            }
        }
        fields.add(t.ID.asc());
        return fields;
    }

    public static Condition applyConditions(JsonChildQueryBuilder<?, EnProduct> cq) {
        if (cq.getCriteria() instanceof ProductCriteria criteria) {
            return new ApplyConditions(cq.getChildTable(), cq.getCtx()).apply(criteria);
        }
        return DSL.noCondition();
    }

    public ProductRepositoryImpl() {
        this(null);
    }

    private ProductRepositoryImpl(PetshopAmbient ambient) {
        super(ambient);
    }

    @Override
    public ProductRepository with(PetshopAmbient ambient) {
        return new ProductRepositoryImpl(ambient);
    }

    @Override
    public List<Integer> countEach(List<ProductCriteria> criteria) {
        var dsl = dsl();
        var context = queryContext(dsl);
        return countEach(dsl, EN_PRODUCT, criteria.stream()
                .map(each -> new ApplyConditions(EN_PRODUCT, context).apply(each))
                .toList());
    }

    @Override
    public int count(ProductCriteria criteria) {
        return dsl().selectCount()
                .from(EN_PRODUCT)
                .where(new ApplyConditions(EN_PRODUCT, queryContext()).apply(criteria))
                .fetchOne()
                .value1();
    }

    @Override
    public List<Product> fetch(ProductCriteria criteria, int offset, int limit) {
        var queryLimit = RowCap.queryLimit(offset, limit);
        var projection = criteria != null && criteria.projection() != null ? criteria.projection() : newProjection();
        return RowCap.fetched(limit, QUERY.withAmbient(ambient())
                .fetchToList(projection, (t, q, ctx) -> {
                    var step = q.where(new ApplyConditions(t, ctx).apply(criteria));
                    step.orderBy(orderingOf(t, criteria, ctx));
                    step.limit(queryLimit);
                    if (offset > 0) {
                        step.offset(offset);
                    }
                }));
    }

    /** The slice and the total the criteria picks, in one statement (framework ADR 0111). */
    @Override
    public Counted<Product> fetchAndCount(ProductCriteria criteria, int offset, int limit) {
        var queryLimit = RowCap.queryLimit(offset, limit);
        var projection = criteria != null && criteria.projection() != null ? criteria.projection() : newProjection();
        var counted = QUERY.withAmbient(ambient())
                .fetchAndCount(projection, (t, ctx) -> new ApplyConditions(t, ctx).apply(criteria),
                        (t, ctx) -> orderingOf(t, criteria, ctx), offset, queryLimit);
        RowCap.fetched(limit, counted.items());
        return counted;
    }

    /**
     * {@code name} and {@code sku} as the mapping reads them; {@code categoryId} and {@code tags} grouped here (a key
     * of a relation, the values of an owned list), by the same rule ({@link DistinctValues#answer}).
     */
    @Override
    public DistinctValues distinctValues(String field, ProductCriteria criteria, DistinctValues.Options options) {
        if ("name".equals(field) || "sku".equals(field)) {
            return QUERY.withAmbient(ambient())
                    .distinctValues(field, (t, ctx) -> new ApplyConditions(t, ctx).apply(criteria), options);
        }
        var checked = DistinctValues.check(options);
        if (checked.text() != null || checked.label() != null) {
            throw new InvalidRequestException("distinct values of en_product." + field + " take no text and no label");
        }
        var dsl = dsl();
        var where = new ApplyConditions(EN_PRODUCT, queryContext(dsl)).apply(criteria);
        var count = DSL.count();
        var candidates = DistinctValues.candidates(checked.limit());
        org.jooq.Result<? extends org.jooq.Record2<?, Integer>> rows;
        if ("categoryId".equals(field)) {
            rows = dsl.select(EN_PRODUCT.CATEGORY_ID, count)
                    .from(EN_PRODUCT)
                    .where(where)
                    .groupBy(EN_PRODUCT.CATEGORY_ID)
                    .orderBy(count.desc(), EN_PRODUCT.CATEGORY_ID)
                    .limit(candidates)
                    .fetch();
        } else if ("tags".equals(field)) {
            var g = EN_PRODUCT_TAG.as("values_tag");
            rows = dsl.select(g.TAG, count)
                    .from(g)
                    .where(g.PRODUCT_ID.in(DSL.select(EN_PRODUCT.ID)
                            .from(EN_PRODUCT)
                            .where(where)))
                    .groupBy(g.TAG)
                    .orderBy(count.desc(), g.TAG)
                    .limit(candidates)
                    .fetch();
        } else {
            throw new InvalidRequestException("distinct values: en_product." + field + " is not read this way");
        }
        var values = rows.stream()
                .filter(row -> checked.blank() || row.value1() != null)
                .map(row -> new DistinctValues.Value(row.value1(), row.value2(), null))
                .toList();
        return DistinctValues.answer(values, checked, rows.size() >= candidates, false);
    }

    @Override
    public boolean insert(Product product, Product projection) {
        var dsl = dsl();
        if (product.id() == null) {
            product.withId(dsl.nextval(SQ_PRODUCT));
        }
        var inserted = NewColumns.of(dsl, EN_PRODUCT, product, projection)
                .put(EN_PRODUCT.ID, product.id())
                .set(Product::sku, EN_PRODUCT.SKU)
                .set(Product::ean, EN_PRODUCT.EAN)
                .setAll(Product::name, name -> nameOf(EN_PRODUCT).write(name, true, ambient()))
                .setAll(Product::line, line -> lineOf(EN_PRODUCT).write(line, true, ambient()))
                .set(Product::category, EN_PRODUCT.CATEGORY_ID, Category::id)
                .set(Product::price, EN_PRODUCT.PRICE)
                .set(Product::cost, EN_PRODUCT.COST)
                .set(Product::supplier, EN_PRODUCT.SUPPLIER_ID, Supplier::id)
                // required, with no default of the column's: a new product is active unless it says otherwise
                .put(EN_PRODUCT.ACTIVE, product.active() == null ? Boolean.TRUE : product.active())
                .execute() > 0;
        if (inserted) {
            OWNED_TAGS.insert(dsl, product.id(), product.tags(), ProductRepositoryImpl::tagRow);
        }
        return inserted;
    }

    @Override
    public boolean update(Product newBean, Product oldBean, Product projection) {
        if (newBean == null) {
            throw new InvalidRequestException("update of Product without the new state");
        }
        var id = requireKey(newBean.id(), "update of Product");
        if (projection == null) {
            projection = newProjection();
            if (oldBean == null) {
                oldBean = new Product();
            }
        }
        var dsl = dsl();
        var columns = ChangedColumns.of(dsl, EN_PRODUCT, newBean, oldBean, projection);
        columns.set(Product::sku, EN_PRODUCT.SKU);
        columns.set(Product::ean, EN_PRODUCT.EAN);
        columns.setAll(Product::name, v -> nameOf(EN_PRODUCT).write(v, false, ambient()));
        columns.setAll(Product::line, v -> lineOf(EN_PRODUCT).write(v, false, ambient()));
        columns.set(ProductRepositoryImpl::categoryIdOf, EN_PRODUCT.CATEGORY_ID);
        columns.set(Product::price, EN_PRODUCT.PRICE);
        columns.set(Product::cost, EN_PRODUCT.COST);
        columns.set(ProductRepositoryImpl::supplierIdOf, EN_PRODUCT.SUPPLIER_ID);
        columns.set(Product::active, EN_PRODUCT.ACTIVE);
        var updated = columns.execute(EN_PRODUCT.ID.eq(id));
        if (columns.changed(ProductRepositoryImpl::tagsOf)) {
            OWNED_TAGS.replace(dsl, id, newBean.tags(), ProductRepositoryImpl::tagRow);
            updated = true;
        }
        return updated;
    }

    /** Needs a criterion; keeps a product that still has stock levels. Takes the tags along. */
    @Override
    public int delete(ProductCriteria criteria) {
        requireFilter("Product", criteria);
        var dsl = dsl();
        var where = new ApplyConditions(EN_PRODUCT, queryContext(dsl)).apply(criteria);
        var l = EN_STOCK_LEVEL.as("used_l");
        if (dsl.fetchExists(DSL.selectOne()
                .from(EN_PRODUCT)
                .where(where, DSL.exists(DSL.selectOne()
                        .from(l)
                        .where(l.PRODUCT_ID.eq(EN_PRODUCT.ID)))))) {
            throw new InvalidRequestException("delete of Product with stock levels");
        }
        OWNED_TAGS.deleteOf(dsl, DSL.select(EN_PRODUCT.ID)
                .from(EN_PRODUCT)
                .where(where));
        return dsl.deleteFrom(EN_PRODUCT)
                .where(where)
                .execute();
    }

    private static Map<Field<?>, Object> tagRow(ProductTag tag, Integer position) {
        return Map.of(EN_PRODUCT_TAG.TAG, tag.tag());
    }

    private static List<String> tagsOf(Product product) {
        return product.tags() == null ? null
                : product.tags()
                        .stream()
                        .map(ProductTag::tag)
                        .toList();
    }

    private static Long categoryIdOf(Product product) {
        return product.category() == null ? null
                : product.category()
                        .id();
    }

    private static Long supplierIdOf(Product product) {
        return product.supplier() == null ? null
                : product.supplier()
                        .id();
    }

    static final class ApplyConditions {

        private final EnProduct t;

        private final QueryContext ctx;

        ApplyConditions(EnProduct t, QueryContext ctx) {
            this.t = t;
            this.ctx = ctx;
        }

        Condition apply(ProductCriteria criteria) {
            if (criteria == null) {
                return DSL.noCondition();
            }
            return CriterionTranslator.and(Arrays.asList(
                    CriterionTranslator.translate(this.t.ID, criteria.productId()),
                    CriterionTranslator.translate(this.t.CATEGORY_ID, criteria.categoryId()),
                    CriterionTranslator.translate(this.t.SUPPLIER_ID, criteria.supplierId()),
                    CriterionTranslator.translate(this.t.SKU, criteria.sku()),
                    CriterionTranslator.translate(this.t.EAN, criteria.ean()),
                    criteria.hasName() ? CriterionTranslator.translate(nameOf(this.t).read(this.ctx), criteria.name())
                            : DSL.noCondition(),
                    CriterionTranslator.translate(this.t.ACTIVE, criteria.active()),
                    CriterionTranslator.translate(this.t.PRICE, criteria.price()),
                    tags(criteria),
                    search(criteria),
                    criteria.hasStockStatus() ? CriterionTranslator.translate(stockStatusOf(this.t, this.ctx), criteria
                            .stockStatus(), StockStatus::name) : DSL.noCondition(),
                    criteria.hasAlert() ? CriterionTranslator.translate(DSL.field(stockStatusOf(this.t, this.ctx).ne(
                            StockStatus.OK.name())), criteria.alert()) : DSL.noCondition(),
                    CriterionTranslator.anyOf(criteria.anyOf(), this::apply)));
        }

        /** Each tag asked for in the product's list. */
        private Condition tags(ProductCriteria criteria) {
            if (!criteria.hasTags()) {
                return DSL.noCondition();
            }
            var each = criteria.tags()
                    .values()
                    .stream()
                    .map(tag -> {
                        var g = EN_PRODUCT_TAG.as("criteria_tag");
                        return DSL.exists(DSL.selectOne()
                                .from(g)
                                .where(g.PRODUCT_ID.eq(this.t.ID), g.TAG.eq(tag)));
                    })
                    .toList();
            return criteria.tags()
                    .disjunctive() ? DSL.or(each) : DSL.and(each);
        }

        private Condition search(ProductCriteria criteria) {
            return FoldedWords.of(criteria.search(), word -> {
                var c = EN_CATEGORY.as("search_c");
                return List.of(
                        FoldedWords.containsFolded(nameOf(this.t).read(this.ctx), word),
                        FoldedWords.containsFolded(this.t.SKU, word),
                        FoldedWords.containsFolded(this.t.EAN, word),
                        DSL.exists(DSL.selectOne()
                                .from(c)
                                .where(c.ID.eq(this.t.CATEGORY_ID), FoldedWords.containsFolded(
                                        CategoryRepositoryImpl.nameOf(c)
                                                .read(this.ctx),
                                        word))));
            });
        }
    }
}

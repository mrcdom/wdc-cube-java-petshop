package br.com.wdc.petshop.persistence.repository;

import static br.com.wdc.petshop.persistence.scheme.Tables.EN_CATEGORY;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_PRODUCT;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_STOCK_LEVEL;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_SUPPLIER;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Record1;
import org.jooq.Select;
import org.jooq.SelectField;
import org.jooq.SortField;
import org.jooq.impl.DSL;

import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.pagination.Counted;
import br.com.wdc.framework.domain.repository.RowCap;
import br.com.wdc.framework.jooq.ChangedColumns;
import br.com.wdc.framework.jooq.CriterionTranslator;
import br.com.wdc.framework.jooq.JsonChildQueryBuilder;
import br.com.wdc.framework.jooq.JsonQuery;
import br.com.wdc.framework.jooq.JsonQueryBuilder;
import br.com.wdc.framework.jooq.NewColumns;
import br.com.wdc.framework.jooq.QueryContext;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.stocklevel.StockLevel;
import br.com.wdc.petshop.domain.stocklevel.StockLevelCriteria;
import br.com.wdc.petshop.domain.stocklevel.StockLevelRepository;
import br.com.wdc.petshop.domain.stocklevel.StockCategoryValue;
import br.com.wdc.petshop.domain.stocklevel.StockNamedSums;
import br.com.wdc.petshop.domain.stocklevel.StockSums;
import br.com.wdc.petshop.domain.stocklevel.StockTotals;
import br.com.wdc.petshop.persistence.scheme.tables.EnStockLevel;

/**
 * The stock levels over jOOQ, by product then unit. Every write keeps the sums of the product's levels on the product
 * ({@code STOCK_TOTAL}, {@code MINIMUM_TOTAL}) in the same transaction.
 */
public class StockLevelRepositoryImpl extends AmbientRepositoryImpl implements StockLevelRepository {

    // @formatter:off
    public static final JsonQuery<StockLevel, EnStockLevel> QUERY = new JsonQueryBuilder<StockLevel, EnStockLevel>()
            .setAlias("sl")
            .setBeanFactory(StockLevel::new)
            .setTableFactory(EN_STOCK_LEVEL::as)
            .setDSLContextSupplier(StockLevelRepositoryImpl::dsl)
            .setOrdering(StockLevelRepositoryImpl::orderingOf)
            .addI32("quantity", l -> l.quantity(), (l, v) -> l.withQuantity(v), t -> t.QUANTITY)
            .addI32("minimum",  l -> l.minimum(),  (l, v) -> l.withMinimum(v),  t -> t.MINIMUM)
            .addStr("batch",    l -> l.batch(),    (l, v) -> l.withBatch(v),    t -> t.BATCH)
            .addDay("expires",  l -> l.expires(),  (l, v) -> l.withExpires(v),  t -> t.EXPIRES)
            .lazy(qb -> qb
                    .addBeanField("product", l -> l.product(), (l, v) -> l.withProduct(v), ProductRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().PRODUCT_ID))
                                    .and(ProductRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.PRODUCT_ID))
                    .addBeanField("unit", l -> l.unit(), (l, v) -> l.withUnit(v), UnitRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().UNIT_ID))
                                    .and(UnitRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.UNIT_ID)))
            .build();
    // @formatter:on

    /** The terms asked for, the tie broken by product, then unit; by product, then unit when none is. */
    public static List<SortField<?>> orderingOf(EnStockLevel t, Object criteria, QueryContext ctx) {
        var fields = new ArrayList<SortField<?>>();
        if (criteria instanceof StockLevelCriteria levelCriteria) {
            var of = new LevelFields(t, ctx);
            var ambient = ctx.ambient(PetshopAmbient.class);
            for (var term : levelCriteria.orderBy()) {
                var descending = term.descending();
                fields.addAll(switch (term.field()) {
                case SKU -> TextOrder.plain(DSL.lower(of.sku()), descending);
                case PRODUCT_NAME -> TextOrder.of(of.productName(), ambient, descending);
                case CATEGORY_NAME -> TextOrder.of(of.categoryName(), ambient, descending);
                case SUPPLIER_NAME -> TextOrder.of(of.supplierName(), ambient, descending);
                case QUANTITY -> TextOrder.plain(t.QUANTITY, descending);
                case MINIMUM -> TextOrder.plain(t.MINIMUM, descending);
                case SHORTAGE -> TextOrder.plain(of.shortage(), descending);
                case STATUS -> TextOrder.plain(of.severity(), descending);
                case COST -> TextOrder.plain(DSL.coalesce(of.cost(), DSL.inline(0)), descending);
                case VALUE -> TextOrder.plain(of.value(of.cost()), descending);
                case BATCH -> TextOrder.of(t.BATCH, ambient, descending);
                // PostgreSQL's own: the nulls (never expiring) last going up, first going down
                case EXPIRES -> TextOrder.plain(t.EXPIRES, descending);
                });
            }
        }
        fields.add(t.PRODUCT_ID.asc());
        fields.add(t.UNIT_ID.asc());
        return fields;
    }

    public static Condition applyConditions(JsonChildQueryBuilder<?, EnStockLevel> cq) {
        if (cq.getCriteria() instanceof StockLevelCriteria criteria) {
            return new ApplyConditions(cq.getChildTable(), cq.getCtx()).apply(criteria);
        }
        return DSL.noCondition();
    }

    public StockLevelRepositoryImpl() {
        this(null);
    }

    private StockLevelRepositoryImpl(PetshopAmbient ambient) {
        super(ambient);
    }

    @Override
    public StockLevelRepository with(PetshopAmbient ambient) {
        return new StockLevelRepositoryImpl(ambient);
    }

    @Override
    public List<Integer> countEach(List<StockLevelCriteria> criteria) {
        var dsl = dsl();
        var context = queryContext(dsl);
        return countEach(dsl, EN_STOCK_LEVEL, criteria.stream()
                .map(each -> new ApplyConditions(EN_STOCK_LEVEL, context).apply(each))
                .toList());
    }

    @Override
    public int count(StockLevelCriteria criteria) {
        return dsl().selectCount()
                .from(EN_STOCK_LEVEL)
                .where(new ApplyConditions(EN_STOCK_LEVEL, queryContext()).apply(criteria))
                .fetchOne()
                .value1();
    }

    @Override
    public List<StockSums> sumsEach(List<StockLevelCriteria> criteria) {
        if (criteria.isEmpty()) {
            return List.of();
        }
        var dsl = dsl();
        var context = queryContext(dsl);
        var t = EN_STOCK_LEVEL.as("sums_l");
        var p = EN_PRODUCT.as("sums_p");
        var of = new LevelFields(t, context);
        var conditions = criteria.stream()
                .map(each -> new ApplyConditions(t, context).apply(each))
                .toList();
        var fields = new ArrayList<SelectField<?>>();
        for (var condition : conditions) {
            fields.addAll(of.sums(p.COST, condition));
        }
        var row = dsl.select(fields)
                .from(t)
                .join(p)
                .on(p.ID.eq(t.PRODUCT_ID))
                .where(DSL.or(conditions))
                .fetchOne();
        var out = new ArrayList<StockSums>(conditions.size());
        for (var i = 0; i < conditions.size(); i++) {
            out.add(row == null ? StockSums.NONE : LevelFields.sumsOf(row, i * LevelFields.SUMS));
        }
        return out;
    }

    @Override
    public List<StockNamedSums> sumsByName(StockLevelCriteria criteria, StockLevelCriteria.Field field,
            Collection<String> names) {
        if (names.isEmpty()) {
            return List.of();
        }
        var dsl = dsl();
        var context = queryContext(dsl);
        var t = EN_STOCK_LEVEL.as("named_l");
        var p = EN_PRODUCT.as("named_p");
        var of = new LevelFields(t, context);
        var name = DSL.coalesce(switch (field) {
        case CATEGORY_NAME -> of.categoryName();
        case SUPPLIER_NAME -> of.supplierName();
        default -> throw new InvalidRequestException("sums of StockLevel by " + field + ": no name");
        }, DSL.inline(""));
        var fields = new ArrayList<SelectField<?>>();
        fields.addAll(of.sums(p.COST, DSL.noCondition()));
        fields.add(name);
        return dsl.select(fields)
                .from(t)
                .join(p)
                .on(p.ID.eq(t.PRODUCT_ID))
                .where(new ApplyConditions(t, context).apply(criteria), name.in(names))
                .groupBy(name)
                .fetch(row -> new StockNamedSums(row.get(name), LevelFields.sumsOf(row, 0)));
    }

    @Override
    public List<StockLevel> fetch(StockLevelCriteria criteria, int offset, int limit) {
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
    public Counted<StockLevel> fetchAndCount(StockLevelCriteria criteria, int offset, int limit) {
        var queryLimit = RowCap.queryLimit(offset, limit);
        var projection = criteria != null && criteria.projection() != null ? criteria.projection() : newProjection();
        var counted = QUERY.withAmbient(ambient())
                .fetchAndCount(projection, (t, ctx) -> new ApplyConditions(t, ctx).apply(criteria),
                        (t, ctx) -> orderingOf(t, criteria, ctx), offset, queryLimit);
        RowCap.fetched(limit, counted.items());
        return counted;
    }

    @Override
    public boolean insert(StockLevel level, StockLevel projection) {
        var key = requireKey(level.key(), "insert of StockLevel");
        var dsl = dsl();
        var inserted = NewColumns.of(dsl, EN_STOCK_LEVEL, level, projection)
                .put(EN_STOCK_LEVEL.PRODUCT_ID, key.productId())
                .put(EN_STOCK_LEVEL.UNIT_ID, key.unitId())
                // required, with no default of the column's: none is 0, and no batch an empty text
                .put(EN_STOCK_LEVEL.QUANTITY, level.quantity() == null ? 0 : level.quantity())
                .put(EN_STOCK_LEVEL.MINIMUM, level.minimum() == null ? 0 : level.minimum())
                .put(EN_STOCK_LEVEL.BATCH, level.batch() == null ? "" : level.batch())
                .set(StockLevel::expires, EN_STOCK_LEVEL.EXPIRES)
                .execute() > 0;
        if (inserted) {
            refreshTotals(dsl, DSL.select(DSL.val(key.productId())));
        }
        return inserted;
    }

    @Override
    public boolean update(StockLevel newBean, StockLevel oldBean, StockLevel projection) {
        if (newBean == null) {
            throw new InvalidRequestException("update of StockLevel without the new state");
        }
        var key = requireKey(newBean.key(), "update of StockLevel");
        if (projection == null) {
            projection = newProjection();
            if (oldBean == null) {
                oldBean = new StockLevel();
            }
        }
        var dsl = dsl();
        var columns = ChangedColumns.of(dsl, EN_STOCK_LEVEL, newBean, oldBean, projection);
        // the quantity and the minimum are in the product's totals
        var quantity = columns.set(StockLevel::quantity, EN_STOCK_LEVEL.QUANTITY);
        var minimum = columns.set(StockLevel::minimum, EN_STOCK_LEVEL.MINIMUM);
        columns.set(StockLevel::batch, EN_STOCK_LEVEL.BATCH, v -> v == null ? "" : v);
        columns.set(StockLevel::expires, EN_STOCK_LEVEL.EXPIRES);
        var updated = columns.execute(EN_STOCK_LEVEL.PRODUCT_ID.eq(key.productId())
                .and(EN_STOCK_LEVEL.UNIT_ID.eq(key.unitId())));
        if (updated && (quantity || minimum)) {
            refreshTotals(dsl, DSL.select(DSL.val(key.productId())));
        }
        return updated;
    }

    /** Needs a criterion. */
    @Override
    public int delete(StockLevelCriteria criteria) {
        requireFilter("StockLevel", criteria);
        var dsl = dsl();
        var where = new ApplyConditions(EN_STOCK_LEVEL, queryContext(dsl)).apply(criteria);
        var products = dsl.selectDistinct(EN_STOCK_LEVEL.PRODUCT_ID)
                .from(EN_STOCK_LEVEL)
                .where(where)
                .fetch(EN_STOCK_LEVEL.PRODUCT_ID);
        var deleted = dsl.deleteFrom(EN_STOCK_LEVEL)
                .where(where)
                .execute();
        if (deleted > 0) {
            dsl.update(EN_PRODUCT)
                    .set(EN_PRODUCT.STOCK_TOTAL, totalOf(false))
                    .set(EN_PRODUCT.MINIMUM_TOTAL, totalOf(true))
                    .where(EN_PRODUCT.ID.in(products))
                    .execute();
        }
        return deleted;
    }

    @Override
    public List<StockTotals> totalsByProduct(StockLevelCriteria criteria) {
        var t = EN_STOCK_LEVEL.as("totals_l");
        var rows = dsl().select(t.PRODUCT_ID, DSL.sum(t.QUANTITY), DSL.sum(t.MINIMUM), DSL.sum(DSL.greatest(t.QUANTITY,
                DSL.inline(0))))
                .from(t)
                .where(new ApplyConditions(t, queryContext()).apply(criteria))
                .groupBy(t.PRODUCT_ID)
                .orderBy(t.PRODUCT_ID.asc())
                .fetch();
        var out = new ArrayList<StockTotals>(rows.size());
        for (var row : rows) {
            out.add(new StockTotals(row.value1(), row.value2()
                    .longValue(),
                    row.value3()
                            .longValue(),
                    row.value4()
                            .longValue()));
        }
        return out;
    }

    @Override
    public List<StockCategoryValue> valueByCategory(StockLevelCriteria criteria) {
        var t = EN_STOCK_LEVEL.as("value_l");
        var p = EN_PRODUCT.as("value_p");
        // in cents, as a long: a quantity times a cost may pass an int
        var value = DSL.sum(DSL.greatest(t.QUANTITY, DSL.inline(0))
                .cast(Long.class)
                .mul(p.COST));
        return dsl().select(p.CATEGORY_ID, value)
                .from(t)
                .join(p)
                .on(p.ID.eq(t.PRODUCT_ID))
                .where(new ApplyConditions(t, queryContext()).apply(criteria), p.CATEGORY_ID.isNotNull(),
                        p.COST.isNotNull())
                .groupBy(p.CATEGORY_ID)
                .orderBy(p.CATEGORY_ID.asc())
                .fetch(row -> new StockCategoryValue(row.value1(), row.value2()
                        .longValue()));
    }

    // :: The product's sums

    /** The sum of the levels' quantities (or minimums) of {@code EN_PRODUCT}'s row; 0 without levels. */
    private static Field<Integer> totalOf(boolean minimum) {
        var l = EN_STOCK_LEVEL.as("total_l");
        return DSL.field(DSL.select(DSL.coalesce(DSL.sum(minimum ? l.MINIMUM : l.QUANTITY), DSL.inline(
                java.math.BigDecimal.ZERO))
                .cast(Integer.class))
                .from(l)
                .where(l.PRODUCT_ID.eq(EN_PRODUCT.ID)));
    }

    /** Writes again the sums of the products {@code productIds} selects. */
    static void refreshTotals(DSLContext dsl, Select<? extends Record1<Long>> productIds) {
        dsl.update(EN_PRODUCT)
                .set(EN_PRODUCT.STOCK_TOTAL, totalOf(false))
                .set(EN_PRODUCT.MINIMUM_TOTAL, totalOf(true))
                .where(EN_PRODUCT.ID.in(productIds))
                .execute();
    }

    /** What a level reads of its product, and what derives from it, as fields of the query over {@code t}. */
    private record LevelFields(EnStockLevel t, QueryContext ctx) {

        /** How many fields {@link #sums} makes. */
        static final int SUMS = 6;

        Field<String> sku() {
            var p = EN_PRODUCT.as("of_p");
            return DSL.field(DSL.select(p.SKU)
                    .from(p)
                    .where(p.ID.eq(this.t.PRODUCT_ID)));
        }

        Field<String> productName() {
            var p = EN_PRODUCT.as("of_p");
            return DSL.field(DSL.select(ProductRepositoryImpl.nameOf(p)
                    .read(this.ctx))
                    .from(p)
                    .where(p.ID.eq(this.t.PRODUCT_ID)));
        }

        Field<Long> categoryId() {
            var p = EN_PRODUCT.as("of_p");
            return DSL.field(DSL.select(p.CATEGORY_ID)
                    .from(p)
                    .where(p.ID.eq(this.t.PRODUCT_ID)));
        }

        Field<String> categoryName() {
            var p = EN_PRODUCT.as("of_p");
            var c = EN_CATEGORY.as("of_c");
            return DSL.field(DSL.select(CategoryRepositoryImpl.nameOf(c)
                    .read(this.ctx))
                    .from(p)
                    .join(c)
                    .on(c.ID.eq(p.CATEGORY_ID))
                    .where(p.ID.eq(this.t.PRODUCT_ID)));
        }

        Field<String> supplierName() {
            var p = EN_PRODUCT.as("of_p");
            var s = EN_SUPPLIER.as("of_s");
            return DSL.field(DSL.select(s.NAME)
                    .from(p)
                    .join(s)
                    .on(s.ID.eq(p.SUPPLIER_ID))
                    .where(p.ID.eq(this.t.PRODUCT_ID)));
        }

        Field<Integer> cost() {
            var p = EN_PRODUCT.as("of_p");
            return DSL.field(DSL.select(p.COST)
                    .from(p)
                    .where(p.ID.eq(this.t.PRODUCT_ID)));
        }

        /** The words a search looks in: the SKU, the product's, category's and supplier's names. */
        Field<String> searched() {
            return DSL.concatWs(DSL.inline(" "), List.of(sku(), productName(), categoryName(), supplierName()));
        }

        Field<Integer> shortage() {
            return DSL.greatest(this.t.MINIMUM.minus(this.t.QUANTITY), DSL.inline(0));
        }

        /** Out of stock 2, below the minimum 1, otherwise 0 ({@code StockStatus.of}). */
        Field<Integer> severity() {
            return DSL.when(this.t.QUANTITY.le(0), DSL.inline(2))
                    .when(this.t.QUANTITY.lt(this.t.MINIMUM), DSL.inline(1))
                    .otherwise(DSL.inline(0));
        }

        /** The positive quantity times {@code cost} (none: 0), in cents, as a long: it may pass an int. */
        Field<Long> value(Field<Integer> cost) {
            return DSL.greatest(this.t.QUANTITY, DSL.inline(0))
                    .cast(Long.class)
                    .mul(DSL.coalesce(cost, DSL.inline(0)));
        }

        Condition alert() {
            return this.t.QUANTITY.le(0)
                    .or(this.t.QUANTITY.lt(this.t.MINIMUM));
        }

        /** The {@link #SUMS} fields of the levels {@code where} picks, {@code cost} the product's joined. */
        List<SelectField<?>> sums(Field<Integer> cost, Condition where) {
            return List.of(DSL.count()
                    .filterWhere(where),
                    DSL.coalesce(DSL.sum(this.t.QUANTITY)
                            .filterWhere(where), DSL.inline(BigDecimal.ZERO)),
                    DSL.coalesce(DSL.sum(shortage())
                            .filterWhere(where), DSL.inline(BigDecimal.ZERO)),
                    DSL.coalesce(DSL.sum(value(cost))
                            .filterWhere(where), DSL.inline(BigDecimal.ZERO)),
                    DSL.count()
                            .filterWhere(where.and(alert())),
                    DSL.count()
                            .filterWhere(where.and(this.t.QUANTITY.le(0))));
        }

        /** The sums in {@code row}'s {@link #SUMS} fields from {@code at}. */
        static StockSums sumsOf(Record row, int at) {
            return new StockSums(row.get(at, Integer.class), row.get(at + 1, Long.class), row.get(at + 2, Long.class),
                    row.get(at + 3, Long.class), row.get(at + 4, Integer.class), row.get(at + 5, Integer.class));
        }
    }

    static final class ApplyConditions {

        private final EnStockLevel t;

        private final QueryContext ctx;

        ApplyConditions(EnStockLevel t, QueryContext ctx) {
            this.t = t;
            this.ctx = ctx;
        }

        Condition apply(StockLevelCriteria criteria) {
            if (criteria == null) {
                return DSL.noCondition();
            }
            var alert = DSL.field(this.t.QUANTITY.le(0)
                    .or(this.t.QUANTITY.lt(this.t.MINIMUM)));
            return CriterionTranslator.and(Arrays.asList(
                    CriterionTranslator.translate(this.t.PRODUCT_ID, criteria.productId()),
                    CriterionTranslator.translate(this.t.UNIT_ID, criteria.unitId()),
                    CriterionTranslator.translate(this.t.QUANTITY, criteria.quantity()),
                    CriterionTranslator.translate(this.t.EXPIRES, criteria.expires()),
                    criteria.hasAlert() ? CriterionTranslator.translate(alert, criteria.alert()) : DSL.noCondition(),
                    criteria.hasCategoryId() ? CriterionTranslator.translate(new LevelFields(this.t, this.ctx)
                            .categoryId(), criteria.categoryId()) : DSL.noCondition(),
                    criteria.hasSearch() ? CriterionTranslator.translate(new LevelFields(this.t, this.ctx).searched(),
                            criteria.search()) : DSL.noCondition(),
                    CriterionTranslator.anyOf(criteria.anyOf(), this::apply)));
        }
    }
}

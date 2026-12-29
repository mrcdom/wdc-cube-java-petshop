package br.com.wdc.petshop.persistence.repository;

import static br.com.wdc.petshop.persistence.scheme.Tables.EN_PRODUCT;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_STOCK_LEVEL;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.Record1;
import org.jooq.Select;
import org.jooq.SortField;
import org.jooq.impl.DSL;

import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.repository.RowCap;
import br.com.wdc.framework.jooq.ChangedColumns;
import br.com.wdc.framework.jooq.CriterionTranslator;
import br.com.wdc.framework.jooq.JsonChildQueryBuilder;
import br.com.wdc.framework.jooq.JsonQuery;
import br.com.wdc.framework.jooq.JsonQueryBuilder;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.stocklevel.StockLevel;
import br.com.wdc.petshop.domain.stocklevel.StockLevelCriteria;
import br.com.wdc.petshop.domain.stocklevel.StockLevelRepository;
import br.com.wdc.petshop.domain.stocklevel.StockCategoryValue;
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

    public static List<SortField<?>> orderingOf(EnStockLevel t, Object criteria) {
        return List.of(t.PRODUCT_ID.asc(), t.UNIT_ID.asc());
    }

    public static Condition applyConditions(JsonChildQueryBuilder<?, EnStockLevel> cq) {
        if (cq.getCriteria() instanceof StockLevelCriteria criteria) {
            return new ApplyConditions(cq.getChildTable()).apply(criteria);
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
        return countEach(dsl(), EN_STOCK_LEVEL, criteria.stream()
                .map(each -> new ApplyConditions(EN_STOCK_LEVEL).apply(each))
                .toList());
    }

    @Override
    public int count(StockLevelCriteria criteria) {
        return dsl().selectCount()
                .from(EN_STOCK_LEVEL)
                .where(new ApplyConditions(EN_STOCK_LEVEL).apply(criteria))
                .fetchOne()
                .value1();
    }

    @Override
    public List<StockLevel> fetch(StockLevelCriteria criteria, int offset, int limit) {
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
    public boolean insert(StockLevel level) {
        var key = requireKey(level.key(), "insert of StockLevel");
        var dsl = dsl();
        var inserted = dsl.insertInto(EN_STOCK_LEVEL)
                .set(EN_STOCK_LEVEL.PRODUCT_ID, key.productId())
                .set(EN_STOCK_LEVEL.UNIT_ID, key.unitId())
                .set(EN_STOCK_LEVEL.QUANTITY, level.quantity() == null ? 0 : level.quantity())
                .set(EN_STOCK_LEVEL.MINIMUM, level.minimum() == null ? 0 : level.minimum())
                .set(EN_STOCK_LEVEL.BATCH, level.batch() == null ? "" : level.batch())
                .set(EN_STOCK_LEVEL.EXPIRES, level.expires())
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
        var where = new ApplyConditions(EN_STOCK_LEVEL).apply(criteria);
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
                .where(new ApplyConditions(t).apply(criteria))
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
                .where(new ApplyConditions(t).apply(criteria), p.CATEGORY_ID.isNotNull(), p.COST.isNotNull())
                .groupBy(p.CATEGORY_ID)
                .orderBy(p.CATEGORY_ID.asc())
                .fetch(row -> new StockCategoryValue(row.value1(), row.value2()
                        .longValue()));
    }

    // :: The product's sums

    /** The sum of the levels' quantities (or minimums) of {@code EN_PRODUCT}'s row; 0 without levels. */
    private static org.jooq.Field<Integer> totalOf(boolean minimum) {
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

    static final class ApplyConditions {

        private final EnStockLevel t;

        ApplyConditions(EnStockLevel t) {
            this.t = t;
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
                    CriterionTranslator.anyOf(criteria.anyOf(), this::apply)));
        }
    }
}

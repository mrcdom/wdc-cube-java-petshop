package br.com.wdc.petshop.persistence.repository;

import static br.com.wdc.petshop.persistence.scheme.Sequences.SQ_STOCK_MOVEMENT;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_STOCK_MOVEMENT;

import java.util.Arrays;
import java.util.List;

import org.jooq.Condition;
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
import br.com.wdc.petshop.domain.stockmovement.StockMovement;
import br.com.wdc.petshop.domain.stockmovement.StockMovementCriteria;
import br.com.wdc.petshop.domain.stockmovement.StockMovementKind;
import br.com.wdc.petshop.domain.stockmovement.StockMovementRepository;
import br.com.wdc.petshop.persistence.scheme.tables.EnStockMovement;

/** The stock movements over jOOQ: by key, or the most recent first. */
public class StockMovementRepositoryImpl extends AmbientRepositoryImpl implements StockMovementRepository {

    // @formatter:off
    public static final JsonQuery<StockMovement, EnStockMovement> QUERY = new JsonQueryBuilder<StockMovement, EnStockMovement>()
            .setAlias("sm")
            .setBeanFactory(StockMovement::new)
            .setTableFactory(EN_STOCK_MOVEMENT::as)
            .setDSLContextSupplier(StockMovementRepositoryImpl::dsl)
            .setOrdering(StockMovementRepositoryImpl::orderingOf)
            .addI64("id",       m -> m.id(),       (m, v) -> m.withId(v),       t -> t.ID)
            .addEnm("kind",     m -> m.kind(),     (m, v) -> m.withKind(v),     StockMovementKind.class, StockMovementKind::valueOf, t -> t.KIND)
            .addI32("quantity", m -> m.quantity(), (m, v) -> m.withQuantity(v), t -> t.QUANTITY)
            .addLdt("at",       m -> m.at(),       (m, v) -> m.withAt(v),       t -> t.HAPPENED_AT)
            .lazy(qb -> qb
                    .addBeanField("product", m -> m.product(), (m, v) -> m.withProduct(v), ProductRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().PRODUCT_ID))
                                    .and(ProductRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.PRODUCT_ID))
                    .addBeanField("unit", m -> m.unit(), (m, v) -> m.withUnit(v), UnitRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().UNIT_ID))
                                    .and(UnitRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.UNIT_ID))
                    .addBeanField("user", m -> m.user(), (m, v) -> m.withUser(v), UserRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().USER_ID))
                                    .and(UserRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.USER_ID)))
            .build();
    // @formatter:on

    /** By key; {@code MOST_RECENT_FIRST}: by moment, descending, then by key. */
    public static List<SortField<?>> orderingOf(EnStockMovement t, Object criteria) {
        if (criteria instanceof StockMovementCriteria movementCriteria
                && movementCriteria.orderBy() == StockMovementCriteria.OrderBy.MOST_RECENT_FIRST) {
            return List.of(t.HAPPENED_AT.desc(), t.ID.asc());
        }
        return List.of(t.ID.asc());
    }

    public static Condition applyConditions(JsonChildQueryBuilder<?, EnStockMovement> cq) {
        if (cq.getCriteria() instanceof StockMovementCriteria criteria) {
            return new ApplyConditions(cq.getChildTable()).apply(criteria);
        }
        return DSL.noCondition();
    }

    public StockMovementRepositoryImpl() {
        this(null);
    }

    private StockMovementRepositoryImpl(PetshopAmbient ambient) {
        super(ambient);
    }

    @Override
    public StockMovementRepository with(PetshopAmbient ambient) {
        return new StockMovementRepositoryImpl(ambient);
    }

    @Override
    public int count(StockMovementCriteria criteria) {
        return dsl().selectCount()
                .from(EN_STOCK_MOVEMENT)
                .where(new ApplyConditions(EN_STOCK_MOVEMENT).apply(criteria))
                .fetchOne()
                .value1();
    }

    @Override
    public List<StockMovement> fetch(StockMovementCriteria criteria, int offset, int limit) {
        var queryLimit = RowCap.queryLimit(offset, limit);
        var projection = criteria != null && criteria.projection() != null ? criteria.projection() : newProjection();
        return RowCap.fetched(limit, QUERY.withAmbient(ambient())
                .fetchToList(projection, (t, q, ctx) -> {
                    var step = q.where(new ApplyConditions(t).apply(criteria));
                    step.orderBy(orderingOf(t, criteria));
                    step.limit(queryLimit);
                    if (offset > 0) {
                        step.offset(offset);
                    }
                }));
    }

    @Override
    public boolean insert(StockMovement movement) {
        var dsl = dsl();
        if (movement.id() == null) {
            movement.withId(dsl.nextval(SQ_STOCK_MOVEMENT));
        }
        return dsl.insertInto(EN_STOCK_MOVEMENT)
                .set(EN_STOCK_MOVEMENT.ID, movement.id())
                .set(EN_STOCK_MOVEMENT.PRODUCT_ID, movement.product() == null ? null : movement.product()
                        .id())
                .set(EN_STOCK_MOVEMENT.UNIT_ID, movement.unit() == null ? null : movement.unit()
                        .id())
                .set(EN_STOCK_MOVEMENT.KIND, movement.kind() == null ? null : movement.kind()
                        .name())
                .set(EN_STOCK_MOVEMENT.QUANTITY, movement.quantity())
                .set(EN_STOCK_MOVEMENT.HAPPENED_AT, movement.at())
                .set(EN_STOCK_MOVEMENT.USER_ID, movement.user() == null ? null : movement.user()
                        .id())
                .execute() > 0;
    }

    @Override
    public boolean update(StockMovement newBean, StockMovement oldBean, StockMovement projection) {
        if (newBean == null) {
            throw new InvalidRequestException("update of StockMovement without the new state");
        }
        var id = requireKey(newBean.id(), "update of StockMovement");
        if (projection == null) {
            projection = newProjection();
            if (oldBean == null) {
                oldBean = new StockMovement();
            }
        }
        var step = dsl().update(EN_STOCK_MOVEMENT)
                .set(EN_STOCK_MOVEMENT.ID, id);
        var changes = false;
        if (Repository.changed(newBean, oldBean, projection, m -> m.product() == null ? null : m.product()
                .id())) {
            step.set(EN_STOCK_MOVEMENT.PRODUCT_ID, newBean.product() == null ? null : newBean.product()
                    .id());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, m -> m.unit() == null ? null : m.unit()
                .id())) {
            step.set(EN_STOCK_MOVEMENT.UNIT_ID, newBean.unit() == null ? null : newBean.unit()
                    .id());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, StockMovement::kind)) {
            step.set(EN_STOCK_MOVEMENT.KIND, newBean.kind() == null ? null : newBean.kind()
                    .name());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, StockMovement::quantity)) {
            step.set(EN_STOCK_MOVEMENT.QUANTITY, newBean.quantity());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, StockMovement::at)) {
            step.set(EN_STOCK_MOVEMENT.HAPPENED_AT, newBean.at());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, m -> m.user() == null ? null : m.user()
                .id())) {
            step.set(EN_STOCK_MOVEMENT.USER_ID, newBean.user() == null ? null : newBean.user()
                    .id());
            changes = true;
        }
        return changes && step.where(EN_STOCK_MOVEMENT.ID.eq(id))
                .execute() > 0;
    }

    /** Needs a criterion. */
    @Override
    public int delete(StockMovementCriteria criteria) {
        requireFilter("StockMovement", criteria);
        return dsl().deleteFrom(EN_STOCK_MOVEMENT)
                .where(new ApplyConditions(EN_STOCK_MOVEMENT).apply(criteria))
                .execute();
    }

    static final class ApplyConditions {

        private final EnStockMovement t;

        ApplyConditions(EnStockMovement t) {
            this.t = t;
        }

        Condition apply(StockMovementCriteria criteria) {
            if (criteria == null) {
                return DSL.noCondition();
            }
            return CriterionTranslator.and(Arrays.asList(
                    CriterionTranslator.translate(this.t.ID, criteria.movementId()),
                    CriterionTranslator.translate(this.t.PRODUCT_ID, criteria.productId()),
                    CriterionTranslator.translate(this.t.UNIT_ID, criteria.unitId()),
                    CriterionTranslator.translate(this.t.KIND, criteria.kind(), StockMovementKind::name),
                    CriterionTranslator.translate(this.t.HAPPENED_AT, criteria.at()),
                    CriterionTranslator.anyOf(criteria.anyOf(), this::apply)));
        }
    }
}

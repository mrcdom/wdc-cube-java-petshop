package br.com.wdc.petshop.persistence.repository;

import static br.com.wdc.petshop.persistence.scheme.Sequences.SQ_PURCHASE_ORDER;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_PURCHASE_ORDER;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_PURCHASE_ORDER_ITEM;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.jooq.Condition;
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
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrder;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderCriteria;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderItem;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderRepository;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderStatus;
import br.com.wdc.petshop.persistence.scheme.tables.EnPurchaseOrder;
import br.com.wdc.petshop.persistence.scheme.tables.EnPurchaseOrderItem;

/** The purchase orders over jOOQ: the items an owned child list; by key, or the most recent first. */
public class PurchaseOrderRepositoryImpl extends AmbientRepositoryImpl implements PurchaseOrderRepository {

    // @formatter:off
    /** An order's items, in order. */
    static final JsonQuery<PurchaseOrderItem, EnPurchaseOrderItem> ITEMS = new JsonQueryBuilder<PurchaseOrderItem, EnPurchaseOrderItem>()
            .setAlias("poi")
            .setBeanFactory(PurchaseOrderItem::new)
            .setTableFactory(EN_PURCHASE_ORDER_ITEM::as)
            .setDSLContextSupplier(PurchaseOrderRepositoryImpl::dsl)
            .setOrdering((t, _) -> List.of(t.POSITION.asc()))
            .addI32("position", i -> i.position(), (i, v) -> i.withPosition(v), t -> t.POSITION)
            .addI32("quantity", i -> i.quantity(), (i, v) -> i.withQuantity(v), t -> t.QUANTITY)
            .addI32("cost",     i -> i.cost(),     (i, v) -> i.withCost(v),     t -> t.COST)
            .lazy(qb -> qb
                    .addBeanField("product", i -> i.product(), (i, v) -> i.withProduct(v), ProductRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().PRODUCT_ID))
                                    .and(ProductRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.PRODUCT_ID)))
            .build();

    public static final JsonQuery<PurchaseOrder, EnPurchaseOrder> QUERY = new JsonQueryBuilder<PurchaseOrder, EnPurchaseOrder>()
            .setAlias("po")
            .setBeanFactory(PurchaseOrder::new)
            .setTableFactory(EN_PURCHASE_ORDER::as)
            .setDSLContextSupplier(PurchaseOrderRepositoryImpl::dsl)
            .setOrdering(PurchaseOrderRepositoryImpl::orderingOf)
            .addI64("id",        o -> o.id(),        (o, v) -> o.withId(v),        t -> t.ID)
            .addEnm("status",    o -> o.status(),    (o, v) -> o.withStatus(v),    PurchaseOrderStatus.class, PurchaseOrderStatus::valueOf, t -> t.STATUS)
            .addLdt("createdAt", o -> o.createdAt(), (o, v) -> o.withCreatedAt(v), t -> t.CREATED_AT)
            .lazy(qb -> qb
                    .addBeanField("supplier", o -> o.supplier(), (o, v) -> o.withSupplier(v), SupplierRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().SUPPLIER_ID))
                                    .and(SupplierRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.SUPPLIER_ID))
                    .addBeanField("unit", o -> o.unit(), (o, v) -> o.withUnit(v), UnitRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().UNIT_ID))
                                    .and(UnitRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.UNIT_ID))
                    .addBeanListField("items", o -> o.items(), (o, v) -> o.withItems(v), ITEMS,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ORDER_ID.eq(cq.getSuperTable().ID))))
            .build();
    // @formatter:on

    private static final OwnedChildren<org.jooq.Record> OWNED_ITEMS = new OwnedChildren<>(EN_PURCHASE_ORDER_ITEM,
            EN_PURCHASE_ORDER_ITEM.ORDER_ID, EN_PURCHASE_ORDER_ITEM.POSITION);

    /** By key; {@code MOST_RECENT_FIRST}: by creation, descending, then by key. */
    public static List<SortField<?>> orderingOf(EnPurchaseOrder t, Object criteria) {
        if (criteria instanceof PurchaseOrderCriteria orderCriteria
                && orderCriteria.orderBy() == PurchaseOrderCriteria.OrderBy.MOST_RECENT_FIRST) {
            return List.of(t.CREATED_AT.desc(), t.ID.asc());
        }
        return List.of(t.ID.asc());
    }

    public static Condition applyConditions(JsonChildQueryBuilder<?, EnPurchaseOrder> cq) {
        if (cq.getCriteria() instanceof PurchaseOrderCriteria criteria) {
            return new ApplyConditions(cq.getChildTable()).apply(criteria);
        }
        return DSL.noCondition();
    }

    public PurchaseOrderRepositoryImpl() {
        this(null);
    }

    private PurchaseOrderRepositoryImpl(PetshopAmbient ambient) {
        super(ambient);
    }

    @Override
    public PurchaseOrderRepository with(PetshopAmbient ambient) {
        return new PurchaseOrderRepositoryImpl(ambient);
    }

    @Override
    public int count(PurchaseOrderCriteria criteria) {
        return dsl().selectCount()
                .from(EN_PURCHASE_ORDER)
                .where(new ApplyConditions(EN_PURCHASE_ORDER).apply(criteria))
                .fetchOne()
                .value1();
    }

    @Override
    public List<PurchaseOrder> fetch(PurchaseOrderCriteria criteria, int offset, int limit) {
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
    public boolean insert(PurchaseOrder order) {
        var dsl = dsl();
        if (order.id() == null) {
            order.withId(dsl.nextval(SQ_PURCHASE_ORDER));
        }
        var inserted = dsl.insertInto(EN_PURCHASE_ORDER)
                .set(EN_PURCHASE_ORDER.ID, order.id())
                .set(EN_PURCHASE_ORDER.SUPPLIER_ID, supplierIdOf(order))
                .set(EN_PURCHASE_ORDER.UNIT_ID, unitIdOf(order))
                .set(EN_PURCHASE_ORDER.STATUS, order.status() == null ? null : order.status()
                        .name())
                .set(EN_PURCHASE_ORDER.CREATED_AT, order.createdAt())
                .execute() > 0;
        if (inserted) {
            OWNED_ITEMS.insert(dsl, order.id(), order.items(), PurchaseOrderRepositoryImpl::itemRow);
        }
        return inserted;
    }

    @Override
    public boolean update(PurchaseOrder newBean, PurchaseOrder oldBean, PurchaseOrder projection) {
        if (newBean == null) {
            throw new InvalidRequestException("update of PurchaseOrder without the new state");
        }
        var id = requireKey(newBean.id(), "update of PurchaseOrder");
        if (projection == null) {
            projection = newProjection();
            if (oldBean == null) {
                oldBean = new PurchaseOrder();
            }
        }
        var dsl = dsl();
        var step = dsl.update(EN_PURCHASE_ORDER)
                .set(EN_PURCHASE_ORDER.ID, id);
        var changes = false;
        if (Repository.changed(newBean, oldBean, projection, PurchaseOrderRepositoryImpl::supplierIdOf)) {
            step.set(EN_PURCHASE_ORDER.SUPPLIER_ID, supplierIdOf(newBean));
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, PurchaseOrderRepositoryImpl::unitIdOf)) {
            step.set(EN_PURCHASE_ORDER.UNIT_ID, unitIdOf(newBean));
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, PurchaseOrder::status)) {
            step.set(EN_PURCHASE_ORDER.STATUS, newBean.status() == null ? null : newBean.status()
                    .name());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, PurchaseOrder::createdAt)) {
            step.set(EN_PURCHASE_ORDER.CREATED_AT, newBean.createdAt());
            changes = true;
        }
        var updated = changes && step.where(EN_PURCHASE_ORDER.ID.eq(id))
                .execute() > 0;
        if (projection.items() != null && !Objects.equals(itemsOf(newBean), itemsOf(oldBean))) {
            OWNED_ITEMS.replace(dsl, id, newBean.items(), PurchaseOrderRepositoryImpl::itemRow);
            updated = true;
        }
        return updated;
    }

    /** Needs a criterion; takes the items along. */
    @Override
    public int delete(PurchaseOrderCriteria criteria) {
        requireFilter("PurchaseOrder", criteria);
        var dsl = dsl();
        var where = new ApplyConditions(EN_PURCHASE_ORDER).apply(criteria);
        OWNED_ITEMS.deleteOf(dsl, DSL.select(EN_PURCHASE_ORDER.ID)
                .from(EN_PURCHASE_ORDER)
                .where(where));
        return dsl.deleteFrom(EN_PURCHASE_ORDER)
                .where(where)
                .execute();
    }

    private static Map<Field<?>, Object> itemRow(PurchaseOrderItem item, Integer position) {
        return Map.of(EN_PURCHASE_ORDER_ITEM.PRODUCT_ID, item.product()
                .id(), EN_PURCHASE_ORDER_ITEM.QUANTITY, item.quantity(), EN_PURCHASE_ORDER_ITEM.COST, item.cost());
    }

    private static List<String> itemsOf(PurchaseOrder order) {
        return order.items() == null ? null : order.items()
                .stream()
                .map(i -> idOf(i.product()) + ":" + i.quantity() + ":" + i.cost())
                .toList();
    }

    private static Long supplierIdOf(PurchaseOrder order) {
        return order.supplier() == null ? null : order.supplier()
                .id();
    }

    private static Long unitIdOf(PurchaseOrder order) {
        return order.unit() == null ? null : order.unit()
                .id();
    }

    static final class ApplyConditions {

        private final EnPurchaseOrder t;

        ApplyConditions(EnPurchaseOrder t) {
            this.t = t;
        }

        Condition apply(PurchaseOrderCriteria criteria) {
            if (criteria == null) {
                return DSL.noCondition();
            }
            return CriterionTranslator.and(Arrays.asList(
                    CriterionTranslator.translate(this.t.ID, criteria.orderId()),
                    CriterionTranslator.translate(this.t.SUPPLIER_ID, criteria.supplierId()),
                    CriterionTranslator.translate(this.t.UNIT_ID, criteria.unitId()),
                    CriterionTranslator.translate(this.t.STATUS, criteria.status(), PurchaseOrderStatus::name),
                    CriterionTranslator.translate(this.t.CREATED_AT, criteria.createdAt()),
                    CriterionTranslator.anyOf(criteria.anyOf(), this::apply)));
        }
    }

    private static Long idOf(Product product) {
        return product == null ? null : product.id();
    }
}

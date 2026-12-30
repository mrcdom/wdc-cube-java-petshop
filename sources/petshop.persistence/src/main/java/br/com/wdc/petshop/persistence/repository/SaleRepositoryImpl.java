package br.com.wdc.petshop.persistence.repository;

import static br.com.wdc.petshop.persistence.scheme.Sequences.SQ_SALE;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_CUSTOMER;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_PRODUCT;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_SALE;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_SALE_ITEM;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_SALE_PAYMENT;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_USER;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.jooq.Condition;
import org.jooq.Field;
import org.jooq.SortField;
import org.jooq.impl.DSL;
import org.jooq.impl.SQLDataType;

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
import br.com.wdc.petshop.domain.cashregister.CashRegister;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.sale.PaymentMethod;
import br.com.wdc.petshop.domain.sale.Sale;
import br.com.wdc.petshop.domain.sale.SaleCategoryProductTotals;
import br.com.wdc.petshop.domain.sale.SaleCategoryTotals;
import br.com.wdc.petshop.domain.sale.SaleCriteria;
import br.com.wdc.petshop.domain.sale.SaleDayTotals;
import br.com.wdc.petshop.domain.sale.SaleItem;
import br.com.wdc.petshop.domain.sale.SaleItemKind;
import br.com.wdc.petshop.domain.sale.SalePayment;
import br.com.wdc.petshop.domain.sale.SalePaymentTotals;
import br.com.wdc.petshop.domain.sale.SaleProductTotals;
import br.com.wdc.petshop.domain.sale.SaleRepository;
import br.com.wdc.petshop.domain.sale.SaleStatus;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.persistence.scheme.tables.EnSale;
import br.com.wdc.petshop.persistence.scheme.tables.EnSaleItem;
import br.com.wdc.petshop.persistence.scheme.tables.EnSalePayment;

/**
 * The sales over jOOQ: the items and the payments owned child lists; by key, or the most recent first; the reports'
 * aggregates as one statement each.
 */
public class SaleRepositoryImpl extends AmbientRepositoryImpl implements SaleRepository {

    /** {@code productTotals}' first line as one number: the sale's key times this, plus the position. */
    private static final long LINE_SPAN = 1_000_000L;

    // @formatter:off
    /** A sale's items, in order. */
    static final JsonQuery<SaleItem, EnSaleItem> ITEMS = new JsonQueryBuilder<SaleItem, EnSaleItem>()
            .setAlias("sit")
            .setBeanFactory(SaleItem::new)
            .setTableFactory(EN_SALE_ITEM::as)
            .setDSLContextSupplier(SaleRepositoryImpl::dsl)
            .setOrdering((t, _) -> List.of(t.POSITION.asc()))
            .addI32("position", i -> i.position(), (i, v) -> i.withPosition(v), t -> t.POSITION)
            .addEnm("kind",     i -> i.kind(),     (i, v) -> i.withKind(v),     SaleItemKind.class, SaleItemKind::valueOf, t -> t.KIND)
            .addI64("refId",    i -> i.refId(),    (i, v) -> i.withRefId(v),    t -> t.REF_ID)
            .addI32("quantity", i -> i.quantity(), (i, v) -> i.withQuantity(v), t -> t.QUANTITY)
            .addI32("price",    i -> i.price(),    (i, v) -> i.withPrice(v),    t -> t.PRICE)
            .addI32("discount", i -> i.discount(), (i, v) -> i.withDiscount(v), t -> t.DISCOUNT)
            // the product or the service by the kind; no key shortcut: an item of the other kind has none
            .lazy(qb -> qb
                    .addBeanField("product", i -> i.product(), (i, v) -> i.withProduct(v), ProductRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().REF_ID))
                                    .and(cq.getSuperTable().KIND.eq(SaleItemKind.PRODUCT.name()))
                                    .and(ProductRepositoryImpl.applyConditions(cq)))
                    .addBeanField("service", i -> i.service(), (i, v) -> i.withService(v), ServiceRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().REF_ID))
                                    .and(cq.getSuperTable().KIND.eq(SaleItemKind.SERVICE.name()))
                                    .and(ServiceRepositoryImpl.applyConditions(cq))))
            .build();

    /** A sale's payments, in order. */
    static final JsonQuery<SalePayment, EnSalePayment> PAYMENTS = new JsonQueryBuilder<SalePayment, EnSalePayment>()
            .setAlias("spy")
            .setBeanFactory(SalePayment::new)
            .setTableFactory(EN_SALE_PAYMENT::as)
            .setDSLContextSupplier(SaleRepositoryImpl::dsl)
            .setOrdering((t, _) -> List.of(t.POSITION.asc()))
            .addI32("position",     p -> p.position(),     (p, v) -> p.withPosition(v),     t -> t.POSITION)
            .addEnm("method",       p -> p.method(),       (p, v) -> p.withMethod(v),       PaymentMethod.class, PaymentMethod::valueOf, t -> t.METHOD)
            .addI32("amount",       p -> p.amount(),       (p, v) -> p.withAmount(v),       t -> t.AMOUNT)
            .addI32("installments", p -> p.installments(), (p, v) -> p.withInstallments(v), t -> t.INSTALLMENTS)
            .build();

    public static final JsonQuery<Sale, EnSale> QUERY = new JsonQueryBuilder<Sale, EnSale>()
            .setAlias("sa")
            .setBeanFactory(Sale::new)
            .setTableFactory(EN_SALE::as)
            .setDSLContextSupplier(SaleRepositoryImpl::dsl)
            .setOrdering(SaleRepositoryImpl::orderingOf)
            .addI64("id",        s -> s.id(),        (s, v) -> s.withId(v),        t -> t.ID)
            .addEnm("status",    s -> s.status(),    (s, v) -> s.withStatus(v),    SaleStatus.class, SaleStatus::valueOf, t -> t.STATUS)
            .addI32("total",     s -> s.total(),     (s, v) -> s.withTotal(v),     t -> t.TOTAL)
            .addLdt("at",        s -> s.at(),        (s, v) -> s.withAt(v),        t -> t.HAPPENED_AT)
            // derived, read-only
            .addI32("itemCount", s -> s.itemCount(), (s, v) -> s.withItemCount(v), t -> itemCountOf(t))
            .lazy(qb -> qb
                    .addBeanField("unit", s -> s.unit(), (s, v) -> s.withUnit(v), UnitRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().UNIT_ID))
                                    .and(UnitRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.UNIT_ID))
                    .addBeanField("cashRegister", s -> s.cashRegister(), (s, v) -> s.withCashRegister(v), CashRegisterRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().CASH_ID))
                                    .and(CashRegisterRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.CASH_ID))
                    .addBeanField("seller", s -> s.seller(), (s, v) -> s.withSeller(v), UserRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().SELLER_ID))
                                    .and(UserRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.SELLER_ID))
                    .addBeanField("customer", s -> s.customer(), (s, v) -> s.withCustomer(v), CustomerRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().CUSTOMER_ID))
                                    .and(CustomerRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.CUSTOMER_ID))
                    .addBeanListField("items", s -> s.items(), (s, v) -> s.withItems(v), ITEMS,
                            cq -> cq.where()
                                    .and(cq.getChildTable().SALE_ID.eq(cq.getSuperTable().ID)))
                    .addBeanListField("payments", s -> s.payments(), (s, v) -> s.withPayments(v), PAYMENTS,
                            cq -> cq.where()
                                    .and(cq.getChildTable().SALE_ID.eq(cq.getSuperTable().ID))))
            .build();
    // @formatter:on

    private static final OwnedChildren<org.jooq.Record> OWNED_ITEMS = new OwnedChildren<>(EN_SALE_ITEM,
            EN_SALE_ITEM.SALE_ID, EN_SALE_ITEM.POSITION);

    private static final OwnedChildren<org.jooq.Record> OWNED_PAYMENTS = new OwnedChildren<>(EN_SALE_PAYMENT,
            EN_SALE_PAYMENT.SALE_ID, EN_SALE_PAYMENT.POSITION);

    /** The sum of the items' quantities of the sale in row {@code t}. */
    static Field<Integer> itemCountOf(EnSale t) {
        var i = EN_SALE_ITEM.as("item_count_i");
        return DSL.field(DSL.select(DSL.coalesce(DSL.sum(i.QUANTITY), DSL.inline(java.math.BigDecimal.ZERO))
                .cast(Integer.class))
                .from(i)
                .where(i.SALE_ID.eq(t.ID)));
    }

    /**
     * The terms asked for ({@code sortBy}), the tie broken by the key; {@code MOST_RECENT_FIRST}: by moment,
     * descending, then by key; by key otherwise.
     */
    public static List<SortField<?>> orderingOf(EnSale t, Object criteria, QueryContext ctx) {
        if (!(criteria instanceof SaleCriteria saleCriteria)) {
            return List.of(t.ID.asc());
        }
        var fields = new ArrayList<SortField<?>>();
        var ambient = ctx.ambient(PetshopAmbient.class);
        for (var term : saleCriteria.sortBy()) {
            var descending = term.descending();
            fields.addAll(switch (term.field()) {
            case ID -> TextOrder.plain(t.ID, descending);
            case AT -> TextOrder.plain(t.HAPPENED_AT, descending);
            case TOTAL -> TextOrder.plain(t.TOTAL, descending);
            case SELLER_NAME -> TextOrder.of(nameOf(EN_USER.as(ctx.alias("osu")), t.SELLER_ID), ambient, descending);
            case CUSTOMER_NAME -> TextOrder.of(customerNameOf(t, ctx), ambient, descending);
            case UNIT_NAME -> TextOrder.of(unitNameOf(t, ctx), ambient, descending);
            case ITEM_COUNT -> TextOrder.plain(itemCountOf(t), descending);
            case STATUS -> TextOrder.plain(t.STATUS, descending);
            });
        }
        if (fields.isEmpty() && saleCriteria.orderBy() == SaleCriteria.OrderBy.MOST_RECENT_FIRST) {
            fields.add(t.HAPPENED_AT.desc());
        }
        fields.add(t.ID.asc());
        return fields;
    }

    /** The seller's name of the sale whose seller is {@code sellerId}. */
    private static Field<String> nameOf(br.com.wdc.petshop.persistence.scheme.tables.EnUser u, Field<Long> sellerId) {
        return DSL.field(DSL.select(u.NAME)
                .from(u)
                .where(u.ID.eq(sellerId)));
    }

    /** The customer's name of the sale in row {@code t}; {@code null} for none. */
    private static Field<String> customerNameOf(EnSale t, QueryContext ctx) {
        var c = EN_CUSTOMER.as(ctx.alias("osc"));
        return DSL.field(DSL.select(c.NAME)
                .from(c)
                .where(c.ID.eq(t.CUSTOMER_ID)));
    }

    /** The unit's name of the sale in row {@code t}. */
    private static Field<String> unitNameOf(EnSale t, QueryContext ctx) {
        var u = br.com.wdc.petshop.persistence.scheme.Tables.EN_UNIT.as(ctx.alias("osn"));
        return DSL.field(DSL.select(u.NAME)
                .from(u)
                .where(u.ID.eq(t.UNIT_ID)));
    }

    public static Condition applyConditions(JsonChildQueryBuilder<?, EnSale> cq) {
        if (cq.getCriteria() instanceof SaleCriteria criteria) {
            return new ApplyConditions(cq.getChildTable()).apply(criteria);
        }
        return DSL.noCondition();
    }

    public SaleRepositoryImpl() {
        this(null);
    }

    private SaleRepositoryImpl(PetshopAmbient ambient) {
        super(ambient);
    }

    @Override
    public SaleRepository with(PetshopAmbient ambient) {
        return new SaleRepositoryImpl(ambient);
    }

    @Override
    public int count(SaleCriteria criteria) {
        return dsl().selectCount()
                .from(EN_SALE)
                .where(new ApplyConditions(EN_SALE).apply(criteria))
                .fetchOne()
                .value1();
    }

    @Override
    public List<Sale> fetch(SaleCriteria criteria, int offset, int limit) {
        var queryLimit = RowCap.queryLimit(offset, limit);
        var projection = criteria != null && criteria.projection() != null ? criteria.projection() : newProjection();
        return RowCap.fetched(limit, QUERY.withAmbient(ambient())
                .fetchToList(projection, (t, q, ctx) -> {
                    var step = q.where(new ApplyConditions(t).apply(criteria));
                    step.orderBy(orderingOf(t, criteria, ctx));
                    step.limit(queryLimit);
                    if (offset > 0) {
                        step.offset(offset);
                    }
                }));
    }

    /** The slice and the total the criteria picks, in one statement (framework ADR 0111). */
    @Override
    public Counted<Sale> fetchAndCount(SaleCriteria criteria, int offset, int limit) {
        var queryLimit = RowCap.queryLimit(offset, limit);
        var projection = criteria != null && criteria.projection() != null ? criteria.projection() : newProjection();
        var counted = QUERY.withAmbient(ambient())
                .fetchAndCount(projection, (t, _) -> new ApplyConditions(t).apply(criteria),
                        (t, ctx) -> orderingOf(t, criteria, ctx), offset, queryLimit);
        RowCap.fetched(limit, counted.items());
        return counted;
    }

    @Override
    public boolean insert(Sale sale, Sale projection) {
        var dsl = dsl();
        if (sale.id() == null) {
            sale.withId(dsl.nextval(SQ_SALE));
        }
        var inserted = NewColumns.of(dsl, EN_SALE, sale, projection)
                .put(EN_SALE.ID, sale.id())
                .set(Sale::unit, EN_SALE.UNIT_ID, Unit::id)
                .set(Sale::cashRegister, EN_SALE.CASH_ID, CashRegister::id)
                .set(Sale::seller, EN_SALE.SELLER_ID, User::id)
                .set(Sale::customer, EN_SALE.CUSTOMER_ID, Customer::id)
                .set(Sale::status, EN_SALE.STATUS, Enum::name)
                .set(Sale::total, EN_SALE.TOTAL)
                .set(Sale::at, EN_SALE.HAPPENED_AT)
                .execute() > 0;
        if (inserted) {
            OWNED_ITEMS.insert(dsl, sale.id(), sale.items(), SaleRepositoryImpl::itemRow);
            OWNED_PAYMENTS.insert(dsl, sale.id(), sale.payments(), SaleRepositoryImpl::paymentRow);
        }
        return inserted;
    }

    @Override
    public boolean update(Sale newBean, Sale oldBean, Sale projection) {
        if (newBean == null) {
            throw new InvalidRequestException("update of Sale without the new state");
        }
        var id = requireKey(newBean.id(), "update of Sale");
        if (projection == null) {
            projection = newProjection();
            if (oldBean == null) {
                oldBean = new Sale();
            }
        }
        var dsl = dsl();
        var columns = ChangedColumns.of(dsl, EN_SALE, newBean, oldBean, projection);
        columns.set(SaleRepositoryImpl::unitIdOf, EN_SALE.UNIT_ID);
        columns.set(SaleRepositoryImpl::cashIdOf, EN_SALE.CASH_ID);
        columns.set(SaleRepositoryImpl::sellerIdOf, EN_SALE.SELLER_ID);
        columns.set(SaleRepositoryImpl::customerIdOf, EN_SALE.CUSTOMER_ID);
        columns.set(Sale::status, EN_SALE.STATUS, v -> v == null ? null : v.name());
        columns.set(Sale::total, EN_SALE.TOTAL);
        columns.set(Sale::at, EN_SALE.HAPPENED_AT);
        var updated = columns.execute(EN_SALE.ID.eq(id));
        if (columns.changed(SaleRepositoryImpl::itemsOf)) {
            OWNED_ITEMS.replace(dsl, id, newBean.items(), SaleRepositoryImpl::itemRow);
            updated = true;
        }
        if (columns.changed(SaleRepositoryImpl::paymentsOf)) {
            OWNED_PAYMENTS.replace(dsl, id, newBean.payments(), SaleRepositoryImpl::paymentRow);
            updated = true;
        }
        return updated;
    }

    /** Needs a criterion; takes the items and the payments along. */
    @Override
    public int delete(SaleCriteria criteria) {
        requireFilter("Sale", criteria);
        var dsl = dsl();
        var where = new ApplyConditions(EN_SALE).apply(criteria);
        var ids = DSL.select(EN_SALE.ID)
                .from(EN_SALE)
                .where(where);
        OWNED_ITEMS.deleteOf(dsl, ids);
        OWNED_PAYMENTS.deleteOf(dsl, ids);
        return dsl.deleteFrom(EN_SALE)
                .where(where)
                .execute();
    }

    private static Map<Field<?>, Object> itemRow(SaleItem item, Integer position) {
        return Map.of(EN_SALE_ITEM.KIND, item.kind()
                .name(), EN_SALE_ITEM.REF_ID, item.refId(), EN_SALE_ITEM.QUANTITY, item.quantity(), EN_SALE_ITEM.PRICE,
                item.price(), EN_SALE_ITEM.DISCOUNT, item.discount() == null ? 0 : item.discount());
    }

    private static Map<Field<?>, Object> paymentRow(SalePayment payment, Integer position) {
        return Map.of(EN_SALE_PAYMENT.METHOD, payment.method()
                .name(), EN_SALE_PAYMENT.AMOUNT, payment.amount(), EN_SALE_PAYMENT.INSTALLMENTS,
                payment
                        .installments() == null ? 1 : payment.installments());
    }

    private static List<List<Object>> itemsOf(Sale sale) {
        return sale.items() == null ? null
                : sale.items()
                        .stream()
                        .map(i -> Arrays.<Object>asList(i.kind(), i.refId(), i.quantity(), i.price(), i.discount()))
                        .toList();
    }

    private static List<List<Object>> paymentsOf(Sale sale) {
        return sale.payments() == null ? null
                : sale.payments()
                        .stream()
                        .map(p -> Arrays.<Object>asList(p.method(), p.amount(), p.installments()))
                        .toList();
    }

    private static Long unitIdOf(Sale sale) {
        return sale.unit() == null ? null
                : sale.unit()
                        .id();
    }

    private static Long cashIdOf(Sale sale) {
        return sale.cashRegister() == null ? null
                : sale.cashRegister()
                        .id();
    }

    private static Long sellerIdOf(Sale sale) {
        return sale.seller() == null ? null
                : sale.seller()
                        .id();
    }

    private static Long customerIdOf(Sale sale) {
        return sale.customer() == null ? null
                : sale.customer()
                        .id();
    }

    // :: The reports' aggregates

    /** Each line's revenue: its price times its quantity, less its discount. */
    private static Field<Integer> revenueOf(EnSaleItem i) {
        return i.PRICE.mul(i.QUANTITY)
                .minus(i.DISCOUNT);
    }

    /** The top category of the product's category ({@code roots}); {@code NULL} for one it does not have. */
    private static Field<Long> rootOf(Field<Long> categoryId, Map<Long, Long> roots) {
        if (roots.isEmpty()) {
            return DSL.inline((Long) null, SQLDataType.BIGINT);
        }
        var cases = DSL.choose(categoryId);
        org.jooq.CaseWhenStep<Long, Long> step = null;
        for (var entry : roots.entrySet()) {
            step = step == null ? cases.when(DSL.inline(entry.getKey()), DSL.inline(entry.getValue()))
                    : step.when(DSL.inline(entry.getKey()), DSL.inline(entry.getValue()));
        }
        return step.otherwise(DSL.inline((Long) null, SQLDataType.BIGINT));
    }

    @Override
    public List<SaleDayTotals> totalsByDay(SaleCriteria criteria) {
        var t = EN_SALE.as("s");
        var day = DSL.cast(t.HAPPENED_AT, SQLDataType.LOCALDATE);
        var seller = DSL.coalesce(t.SELLER_ID, DSL.inline(0L));
        var rows = dsl().select(day, t.UNIT_ID, seller, DSL.count(), DSL.coalesce(DSL.sum(t.TOTAL), DSL.inline(
                java.math.BigDecimal.ZERO)), DSL.min(t.ID))
                .from(t)
                .where(new ApplyConditions(t).apply(criteria))
                .groupBy(day, t.UNIT_ID, seller)
                .orderBy(day.asc(), t.UNIT_ID.asc(), seller.asc())
                .fetch();
        var out = new ArrayList<SaleDayTotals>(rows.size());
        for (var row : rows) {
            out.add(new SaleDayTotals(row.value1(), row.value2(), row.value3(), row.value4(), row.value5()
                    .longValue(), row.value6()));
        }
        return out;
    }

    @Override
    public List<SalePaymentTotals> paymentTotals(SaleCriteria criteria) {
        var s = EN_SALE.as("payment_sale");
        var p = EN_SALE_PAYMENT.as("payment");
        var rows = dsl().select(p.METHOD, DSL.sum(p.AMOUNT))
                .from(p)
                .join(s)
                .on(p.SALE_ID.eq(s.ID))
                .where(new ApplyConditions(s).apply(criteria))
                .groupBy(p.METHOD)
                .orderBy(p.METHOD.asc())
                .fetch();
        var out = new ArrayList<SalePaymentTotals>(rows.size());
        for (var row : rows) {
            out.add(new SalePaymentTotals(PaymentMethod.valueOf(row.value1()), row.value2()
                    .longValue()));
        }
        return out;
    }

    @Override
    public List<SaleProductTotals> productTotals(SaleCriteria criteria) {
        var t = EN_SALE.as("s");
        var i = EN_SALE_ITEM.as("i");
        var firstLine = DSL.min(t.ID.mul(LINE_SPAN)
                .plus(i.POSITION));
        var rows = dsl().select(t.UNIT_ID, i.REF_ID, DSL.count(), DSL.sum(i.QUANTITY), DSL.sum(revenueOf(i)),
                firstLine)
                .from(i)
                .join(t)
                .on(i.SALE_ID.eq(t.ID))
                .where(i.KIND.eq(SaleItemKind.PRODUCT.name()), new ApplyConditions(t).apply(criteria))
                .groupBy(t.UNIT_ID, i.REF_ID)
                .orderBy(t.UNIT_ID.asc(), firstLine.asc())
                .fetch();
        var out = new ArrayList<SaleProductTotals>(rows.size());
        for (var row : rows) {
            long first = row.value6();
            out.add(new SaleProductTotals(row.value1(), row.value2(), row.value3(), row.value4()
                    .longValue(),
                    row.value5()
                            .longValue(),
                    first / LINE_SPAN, (int) (first % LINE_SPAN)));
        }
        return out;
    }

    @Override
    public List<SaleCategoryTotals> categoryTotals(SaleCriteria criteria, Map<Long, Long> roots) {
        var s = EN_SALE.as("category_sale");
        var i = EN_SALE_ITEM.as("category_item");
        var p = EN_PRODUCT.as("category_product");
        var root = rootOf(p.CATEGORY_ID, roots);
        var revenue = DSL.sum(revenueOf(i));
        var rows = dsl().select(root, DSL.count(), DSL.sum(i.QUANTITY), revenue, DSL.countDistinct(s.CUSTOMER_ID))
                .from(i)
                .join(s)
                .on(i.SALE_ID.eq(s.ID))
                .join(p)
                .on(p.ID.eq(i.REF_ID))
                .where(i.KIND.eq(SaleItemKind.PRODUCT.name()), root.isNotNull(), new ApplyConditions(s).apply(
                        criteria))
                .groupBy(root)
                .orderBy(revenue.desc(), root.asc())
                .fetch();
        var out = new ArrayList<SaleCategoryTotals>(rows.size());
        for (var row : rows) {
            out.add(new SaleCategoryTotals(row.value1(), row.value2(), row.value3()
                    .longValue(),
                    row.value4()
                            .longValue(),
                    row.value5()));
        }
        return out;
    }

    @Override
    public List<SaleCategoryProductTotals> topProductsByCategory(SaleCriteria criteria, Map<Long, Long> roots,
            int perCategory) {
        var s = EN_SALE.as("top_sale");
        var i = EN_SALE_ITEM.as("top_item");
        var p = EN_PRODUCT.as("top_product");
        var rootExpr = rootOf(p.CATEGORY_ID, roots);
        var root = rootExpr.as("category_id");
        var quantity = DSL.sum(i.QUANTITY)
                .as("quantity");
        var revenue = DSL.sum(revenueOf(i));
        var rank = DSL.rowNumber()
                .over(DSL.partitionBy(rootExpr)
                        .orderBy(revenue.desc(), i.REF_ID.asc()))
                .as("rank");
        var grouped = DSL.select(root, i.REF_ID.as("product_id"), quantity, revenue.as("revenue"), rank)
                .from(i)
                .join(s)
                .on(i.SALE_ID.eq(s.ID))
                .join(p)
                .on(p.ID.eq(i.REF_ID))
                .where(i.KIND.eq(SaleItemKind.PRODUCT.name()), rootExpr.isNotNull(), new ApplyConditions(s).apply(
                        criteria))
                .groupBy(rootExpr, i.REF_ID)
                .asTable("top");
        var category = grouped.field("category_id", Long.class);
        var product = grouped.field("product_id", Long.class);
        var sold = grouped.field("quantity", java.math.BigDecimal.class);
        var earned = grouped.field("revenue", java.math.BigDecimal.class);
        var rows = dsl().select(category, product, sold, earned)
                .from(grouped)
                .where(grouped.field("rank", Integer.class)
                        .le(perCategory))
                .orderBy(category.asc(), earned.desc(), product.asc())
                .fetch();
        var out = new ArrayList<SaleCategoryProductTotals>(rows.size());
        for (var row : rows) {
            out.add(new SaleCategoryProductTotals(row.value1(), row.value2(), row.value3()
                    .longValue(),
                    row.value4()
                            .longValue()));
        }
        return out;
    }

    static final class ApplyConditions {

        private final EnSale t;

        ApplyConditions(EnSale t) {
            this.t = t;
        }

        Condition apply(SaleCriteria criteria) {
            if (criteria == null) {
                return DSL.noCondition();
            }
            return CriterionTranslator.and(Arrays.asList(
                    CriterionTranslator.translate(this.t.ID, criteria.saleId()),
                    CriterionTranslator.translate(this.t.UNIT_ID, criteria.unitId()),
                    CriterionTranslator.translate(this.t.CASH_ID, criteria.cashId()),
                    CriterionTranslator.translate(this.t.SELLER_ID, criteria.sellerId()),
                    CriterionTranslator.translate(this.t.CUSTOMER_ID, criteria.customerId()),
                    CriterionTranslator.translate(this.t.STATUS, criteria.status(), SaleStatus::name),
                    CriterionTranslator.translate(this.t.HAPPENED_AT, criteria.at()),
                    withItem(criteria),
                    withPayment(criteria),
                    search(criteria),
                    CriterionTranslator.anyOf(criteria.anyOf(), this::apply)));
        }

        /** An item of the product. */
        private Condition withItem(SaleCriteria criteria) {
            if (!criteria.hasProductId()) {
                return DSL.noCondition();
            }
            var i = EN_SALE_ITEM.as("item_of_sale");
            return DSL.exists(DSL.selectOne()
                    .from(i)
                    .where(i.SALE_ID.eq(this.t.ID), i.KIND.eq(SaleItemKind.PRODUCT.name()), CriterionTranslator
                            .translate(i.REF_ID, criteria.productId())));
        }

        /** A payment of the method. */
        private Condition withPayment(SaleCriteria criteria) {
            if (!criteria.hasPaymentMethod()) {
                return DSL.noCondition();
            }
            var p = EN_SALE_PAYMENT.as("payment_of_sale");
            return DSL.exists(DSL.selectOne()
                    .from(p)
                    .where(p.SALE_ID.eq(this.t.ID), CriterionTranslator.translate(p.METHOD, criteria
                            .paymentMethod(), PaymentMethod::name)));
        }

        /** Each word in the sale's number, the customer's name or the seller's name. */
        private Condition search(SaleCriteria criteria) {
            return FoldedWords.of(criteria.search(), word -> {
                var c = EN_CUSTOMER.as("search_cu");
                var u = EN_USER.as("search_us");
                return List.of(
                        DSL.position(DSL.cast(this.t.ID, SQLDataType.VARCHAR), DSL.val(word))
                                .gt(0),
                        DSL.exists(DSL.selectOne()
                                .from(c)
                                .where(c.ID.eq(this.t.CUSTOMER_ID), FoldedWords.containsFolded(c.NAME, word))),
                        DSL.exists(DSL.selectOne()
                                .from(u)
                                .where(u.ID.eq(this.t.SELLER_ID), FoldedWords.containsFolded(u.NAME, word))));
            });
        }
    }
}

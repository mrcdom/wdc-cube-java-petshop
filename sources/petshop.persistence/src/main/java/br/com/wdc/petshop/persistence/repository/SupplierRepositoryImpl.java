package br.com.wdc.petshop.persistence.repository;

import static br.com.wdc.petshop.persistence.scheme.Sequences.SQ_SUPPLIER;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_PRODUCT;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_PURCHASE_ORDER;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_SUPPLIER;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_SUPPLIER_CONTACT;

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
import br.com.wdc.framework.domain.repository.RowCap;
import br.com.wdc.framework.jooq.ChangedColumns;
import br.com.wdc.framework.jooq.CriterionTranslator;
import br.com.wdc.framework.jooq.JsonChildQueryBuilder;
import br.com.wdc.framework.jooq.JsonQuery;
import br.com.wdc.framework.jooq.JsonQueryBuilder;
import br.com.wdc.framework.jooq.NewColumns;
import br.com.wdc.framework.jooq.QueryContext;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderStatus;
import br.com.wdc.petshop.domain.supplier.Supplier;
import br.com.wdc.petshop.domain.supplier.SupplierContact;
import br.com.wdc.petshop.domain.supplier.SupplierCriteria;
import br.com.wdc.petshop.domain.supplier.SupplierRepository;
import br.com.wdc.petshop.persistence.scheme.tables.EnSupplier;
import br.com.wdc.petshop.persistence.scheme.tables.EnSupplierContact;

/** The suppliers over jOOQ: the contacts an owned child list; by key; the search folded. */
public class SupplierRepositoryImpl extends AmbientRepositoryImpl implements SupplierRepository {

    // @formatter:off
    /** A supplier's contacts, in order. */
    static final JsonQuery<SupplierContact, EnSupplierContact> CONTACTS = new JsonQueryBuilder<SupplierContact, EnSupplierContact>()
            .setAlias("sct")
            .setBeanFactory(SupplierContact::new)
            .setTableFactory(EN_SUPPLIER_CONTACT::as)
            .setDSLContextSupplier(SupplierRepositoryImpl::dsl)
            .setOrdering((t, _) -> List.of(t.POSITION.asc()))
            .addI32("position", c -> c.position(), (c, v) -> c.withPosition(v), t -> t.POSITION)
            .addStr("name",     c -> c.name(),     (c, v) -> c.withName(v),     t -> t.NAME)
            .addStr("phone",    c -> c.phone(),    (c, v) -> c.withPhone(v),    t -> t.PHONE)
            .addStr("email",    c -> c.email(),    (c, v) -> c.withEmail(v),    t -> t.EMAIL)
            .build();

    public static final JsonQuery<Supplier, EnSupplier> QUERY = new JsonQueryBuilder<Supplier, EnSupplier>()
            .setAlias("su")
            .setBeanFactory(Supplier::new)
            .setTableFactory(EN_SUPPLIER::as)
            .setDSLContextSupplier(SupplierRepositoryImpl::dsl)
            .setOrdering(SupplierRepositoryImpl::orderingOf)
            .addI64("id",           s -> s.id(),           (s, v) -> s.withId(v),           t -> t.ID)
            .addStr("name",         s -> s.name(),         (s, v) -> s.withName(v),         t -> t.NAME)
            .addStr("cnpj",         s -> s.cnpj(),         (s, v) -> s.withCnpj(v),         t -> t.CNPJ)
            .addI32("leadDays",     s -> s.leadDays(),     (s, v) -> s.withLeadDays(v),     t -> t.LEAD_DAYS)
            // derived, read-only
            .addI32("productCount",   s -> s.productCount(),   (s, v) -> s.withProductCount(v),   t -> productCountOf(t))
            .addI32("openOrderCount", s -> s.openOrderCount(), (s, v) -> s.withOpenOrderCount(v), t -> openOrderCountOf(t))
            .lazy(qb -> qb
                    .addBeanListField("contacts", s -> s.contacts(), (s, v) -> s.withContacts(v), CONTACTS,
                            cq -> cq.where()
                                    .and(cq.getChildTable().SUPPLIER_ID.eq(cq.getSuperTable().ID)))
                    .addBeanListField("products", s -> s.products(), (s, v) -> s.withProducts(v), ProductRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().SUPPLIER_ID.eq(cq.getSuperTable().ID))
                                    .and(ProductRepositoryImpl.applyConditions(cq)))
                    .addBeanListField("orders", s -> s.orders(), (s, v) -> s.withOrders(v), PurchaseOrderRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().SUPPLIER_ID.eq(cq.getSuperTable().ID))
                                    .and(PurchaseOrderRepositoryImpl.applyConditions(cq))))
            .build();
    // @formatter:on

    private static final OwnedChildren<org.jooq.Record> OWNED_CONTACTS = new OwnedChildren<>(EN_SUPPLIER_CONTACT,
            EN_SUPPLIER_CONTACT.SUPPLIER_ID, EN_SUPPLIER_CONTACT.POSITION);

    /** How many products the supplier in row {@code t} supplies. */
    static Field<Integer> productCountOf(EnSupplier t) {
        var p = EN_PRODUCT.as("supplier_count_p");
        return DSL.field(DSL.selectCount()
                .from(p)
                .where(p.SUPPLIER_ID.eq(t.ID)));
    }

    /** How many of the supplier's orders in row {@code t} are not received yet. */
    static Field<Integer> openOrderCountOf(EnSupplier t) {
        var o = EN_PURCHASE_ORDER.as("supplier_open_o");
        return DSL.field(DSL.selectCount()
                .from(o)
                .where(o.SUPPLIER_ID.eq(t.ID), o.STATUS.ne(PurchaseOrderStatus.RECEIVED.name())));
    }

    /** The terms asked for, the tie broken by the key; by key when none is. */
    public static List<SortField<?>> orderingOf(EnSupplier t, Object criteria, QueryContext ctx) {
        var fields = new ArrayList<SortField<?>>();
        if (criteria instanceof SupplierCriteria supplierCriteria) {
            var ambient = ctx.ambient(PetshopAmbient.class);
            for (var term : supplierCriteria.orderBy()) {
                var descending = term.descending();
                fields.addAll(switch (term.field()) {
                case ID -> TextOrder.plain(t.ID, descending);
                case NAME -> TextOrder.of(t.NAME, ambient, descending);
                case CNPJ -> TextOrder.plain(t.CNPJ, descending);
                case LEAD_DAYS -> TextOrder.plain(t.LEAD_DAYS, descending);
                case PRODUCT_COUNT -> TextOrder.plain(productCountOf(t), descending);
                case OPEN_ORDERS -> TextOrder.plain(openOrderCountOf(t), descending);
                });
            }
        }
        fields.add(t.ID.asc());
        return fields;
    }

    public static Condition applyConditions(JsonChildQueryBuilder<?, EnSupplier> cq) {
        if (cq.getCriteria() instanceof SupplierCriteria criteria) {
            return new ApplyConditions(cq.getChildTable()).apply(criteria);
        }
        return DSL.noCondition();
    }

    public SupplierRepositoryImpl() {
        this(null);
    }

    private SupplierRepositoryImpl(PetshopAmbient ambient) {
        super(ambient);
    }

    @Override
    public SupplierRepository with(PetshopAmbient ambient) {
        return new SupplierRepositoryImpl(ambient);
    }

    @Override
    public int count(SupplierCriteria criteria) {
        return dsl().selectCount()
                .from(EN_SUPPLIER)
                .where(new ApplyConditions(EN_SUPPLIER).apply(criteria))
                .fetchOne()
                .value1();
    }

    @Override
    public List<Supplier> fetch(SupplierCriteria criteria, int offset, int limit) {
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
    public Counted<Supplier> fetchAndCount(SupplierCriteria criteria, int offset, int limit) {
        var queryLimit = RowCap.queryLimit(offset, limit);
        var projection = criteria != null && criteria.projection() != null ? criteria.projection() : newProjection();
        var counted = QUERY.withAmbient(ambient())
                .fetchAndCount(projection, (t, _) -> new ApplyConditions(t).apply(criteria),
                        (t, ctx) -> orderingOf(t, criteria, ctx), offset, queryLimit);
        RowCap.fetched(limit, counted.items());
        return counted;
    }

    @Override
    public boolean insert(Supplier supplier, Supplier projection) {
        var dsl = dsl();
        if (supplier.id() == null) {
            supplier.withId(dsl.nextval(SQ_SUPPLIER));
        }
        var inserted = NewColumns.of(dsl, EN_SUPPLIER, supplier, projection)
                .put(EN_SUPPLIER.ID, supplier.id())
                .set(Supplier::name, EN_SUPPLIER.NAME)
                .set(Supplier::cnpj, EN_SUPPLIER.CNPJ)
                .set(Supplier::leadDays, EN_SUPPLIER.LEAD_DAYS)
                .execute() > 0;
        if (inserted) {
            OWNED_CONTACTS.insert(dsl, supplier.id(), supplier.contacts(), SupplierRepositoryImpl::contactRow);
        }
        return inserted;
    }

    @Override
    public boolean update(Supplier newBean, Supplier oldBean, Supplier projection) {
        if (newBean == null) {
            throw new InvalidRequestException("update of Supplier without the new state");
        }
        var id = requireKey(newBean.id(), "update of Supplier");
        if (projection == null) {
            projection = newProjection();
            if (oldBean == null) {
                oldBean = new Supplier();
            }
        }
        var dsl = dsl();
        var columns = ChangedColumns.of(dsl, EN_SUPPLIER, newBean, oldBean, projection);
        columns.set(Supplier::name, EN_SUPPLIER.NAME);
        columns.set(Supplier::cnpj, EN_SUPPLIER.CNPJ);
        columns.set(Supplier::leadDays, EN_SUPPLIER.LEAD_DAYS);
        var updated = columns.execute(EN_SUPPLIER.ID.eq(id));
        if (columns.changed(SupplierRepositoryImpl::contactsOf)) {
            OWNED_CONTACTS.replace(dsl, id, newBean.contacts(), SupplierRepositoryImpl::contactRow);
            updated = true;
        }
        return updated;
    }

    /** Needs a criterion; takes the contacts along. The caller checks the products and the orders first. */
    @Override
    public int delete(SupplierCriteria criteria) {
        requireFilter("Supplier", criteria);
        var dsl = dsl();
        var where = new ApplyConditions(EN_SUPPLIER).apply(criteria);
        OWNED_CONTACTS.deleteOf(dsl, DSL.select(EN_SUPPLIER.ID)
                .from(EN_SUPPLIER)
                .where(where));
        return dsl.deleteFrom(EN_SUPPLIER)
                .where(where)
                .execute();
    }

    private static Map<Field<?>, Object> contactRow(SupplierContact contact, Integer position) {
        return Map.of(EN_SUPPLIER_CONTACT.NAME, contact.name(), EN_SUPPLIER_CONTACT.PHONE, contact.phone() == null ? ""
                : contact.phone(), EN_SUPPLIER_CONTACT.EMAIL, contact.email() == null ? "" : contact.email());
    }

    private static List<String> contactsOf(Supplier supplier) {
        return supplier.contacts() == null ? null
                : supplier.contacts()
                        .stream()
                        .map(c -> c.name() + "~" + c.phone() + "~" + c.email())
                        .toList();
    }

    static final class ApplyConditions {

        private final EnSupplier t;

        ApplyConditions(EnSupplier t) {
            this.t = t;
        }

        Condition apply(SupplierCriteria criteria) {
            if (criteria == null) {
                return DSL.noCondition();
            }
            return CriterionTranslator.and(Arrays.asList(
                    CriterionTranslator.translate(this.t.ID, criteria.supplierId()),
                    CriterionTranslator.translate(this.t.NAME, criteria.name()),
                    CriterionTranslator.translate(this.t.CNPJ, criteria.cnpj()),
                    search(criteria),
                    CriterionTranslator.anyOf(criteria.anyOf(), this::apply)));
        }

        private Condition search(SupplierCriteria criteria) {
            return FoldedWords.of(criteria.search(), word -> {
                var c = EN_SUPPLIER_CONTACT.as("search_sc");
                return List.of(
                        FoldedWords.containsFolded(this.t.NAME, word),
                        FoldedWords.containsFolded(this.t.CNPJ, word),
                        DSL.exists(DSL.selectOne()
                                .from(c)
                                .where(c.SUPPLIER_ID.eq(this.t.ID), FoldedWords.containsFolded(c.NAME, word))));
            });
        }
    }
}

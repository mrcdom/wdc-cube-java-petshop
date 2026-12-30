package br.com.wdc.petshop.persistence.repository;

import static br.com.wdc.petshop.persistence.scheme.Sequences.SQ_CUSTOMER;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_CUSTOMER;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_CUSTOMER_PHONE;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_PET;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_SALE;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_UNIT;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_VISIT;

import java.time.LocalDate;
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
import br.com.wdc.framework.jooq.Zoneless;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.customer.CustomerPhone;
import br.com.wdc.petshop.domain.customer.CustomerReferral;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.customer.CustomerSituation;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.persistence.scheme.tables.EnCustomer;
import br.com.wdc.petshop.persistence.scheme.tables.EnCustomerPhone;

/**
 * The customers over jOOQ: the phones an owned child list; the pet count and the situation derived in the query, the
 * situation on the ambient's day; ordered by the terms asked for, the tie broken by the key.
 */
public class CustomerRepositoryImpl extends AmbientRepositoryImpl implements CustomerRepository {

    // @formatter:off
    /** A customer's phones, in their order. */
    static final JsonQuery<CustomerPhone, EnCustomerPhone> PHONES = new JsonQueryBuilder<CustomerPhone, EnCustomerPhone>()
            .setAlias("cph")
            .setBeanFactory(CustomerPhone::new)
            .setTableFactory(EN_CUSTOMER_PHONE::as)
            .setDSLContextSupplier(CustomerRepositoryImpl::dsl)
            .setOrdering((t, _) -> List.of(t.POSITION.asc()))
            .addI32("position", p -> p.position(), (p, v) -> p.withPosition(v), t -> t.POSITION)
            .addStr("phone",    p -> p.phone(),    (p, v) -> p.withPhone(v),    t -> t.PHONE)
            .build();

    public static final JsonQuery<Customer, EnCustomer> QUERY = new JsonQueryBuilder<Customer, EnCustomer>()
            .setAlias("cu")
            .setBeanFactory(Customer::new)
            .setTableFactory(EN_CUSTOMER::as)
            .setDSLContextSupplier(CustomerRepositoryImpl::dsl)
            .setOrdering(CustomerRepositoryImpl::orderingOf)
            .setProjectionCheck(CustomerRepositoryImpl::checkProjection)
            .addI64("id",        c -> c.id(),        (c, v) -> c.withId(v),        t -> t.ID)
            .addStr("name",      c -> c.name(),      (c, v) -> c.withName(v),      t -> t.NAME)
            .addStr("cpf",       c -> c.cpf(),       (c, v) -> c.withCpf(v),       t -> t.CPF)
            .addStr("email",     c -> c.email(),     (c, v) -> c.withEmail(v),     t -> t.EMAIL)
            .addStr("cep",       c -> c.cep(),       (c, v) -> c.withCep(v),       t -> t.CEP)
            .addStr("address",   c -> c.address(),   (c, v) -> c.withAddress(v),   t -> t.ADDRESS)
            .addBit("marketing", c -> c.marketing(), (c, v) -> c.withMarketing(v), t -> t.MARKETING)
            .addI32("balance",   c -> c.balance(),   (c, v) -> c.withBalance(v),   t -> t.BALANCE)
            .addLdt("createdAt", c -> c.createdAt(), (c, v) -> c.withCreatedAt(v), t -> t.CREATED_AT)
            // derived, read-only: the pet count, and the situation on the ambient's day
            .addI32("petCount",  c -> c.petCount(),  (c, v) -> c.withPetCount(v),  t -> petCountOf(t))
            .addEnm("situation", c -> c.situation(), (c, v) -> c.withSituation(v), CustomerSituation.class, CustomerSituation::valueOf,
                    (t, ctx) -> situationOf(t, ctx.ambient(PetshopAmbient.class).day()))
            .lazy(qb -> qb
                    .addBeanField("unit", c -> c.unit(), (c, v) -> c.withUnit(v), UnitRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().UNIT_ID))
                                    .and(UnitRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.UNIT_ID))
                    .addBeanField("referredBy", c -> c.referredBy(), (c, v) -> c.withReferredBy(v), CustomerRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().REFERRED_BY))
                                    .and(CustomerRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.REFERRED_BY))
                    .addBeanListField("phones", c -> c.phones(), (c, v) -> c.withPhones(v), PHONES,
                            cq -> cq.where()
                                    .and(cq.getChildTable().CUSTOMER_ID.eq(cq.getSuperTable().ID)))
                    .addBeanListField("pets", c -> c.pets(), (c, v) -> c.withPets(v), PetRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().CUSTOMER_ID.eq(cq.getSuperTable().ID))
                                    .and(PetRepositoryImpl.applyConditions(cq))))
            .build();
    // @formatter:on

    private static final OwnedChildren<org.jooq.Record> OWNED_PHONES = new OwnedChildren<>(EN_CUSTOMER_PHONE,
            EN_CUSTOMER_PHONE.CUSTOMER_ID, EN_CUSTOMER_PHONE.POSITION);

    /**
     * The situation of the customer in row {@code t} on {@code day} ({@link CustomerSituation}): a debtor with a
     * negative balance; active when the most recent of the registration, the last visit of one of their pets that was
     * not cancelled and the last paid sale to them (those two up to that day) is at most
     * {@link CustomerSituation#INACTIVE_AFTER_DAYS} days old; else inactive.
     */
    static Field<String> situationOf(EnCustomer t, LocalDate day) {
        var since = Zoneless.value(day.minusDays(CustomerSituation.INACTIVE_AFTER_DAYS));
        var next = Zoneless.value(day.plusDays(1)
                .atStartOfDay());
        var v = EN_VISIT.as("situation_v");
        var p = EN_PET.as("situation_p");
        var lastVisit = DSL.field(DSL.select(DSL.max(v.STARTS_AT))
                .from(v)
                .join(p)
                .on(p.ID.eq(v.PET_ID))
                .where(p.CUSTOMER_ID.eq(t.ID),
                        v.STATUS.ne(br.com.wdc.petshop.domain.visit.VisitStatus.CANCELLED.name()),
                        v.STARTS_AT.lt(next)));
        var s = EN_SALE.as("situation_s");
        var lastSale = DSL.field(DSL.select(DSL.max(s.HAPPENED_AT))
                .from(s)
                .where(s.CUSTOMER_ID.eq(t.ID), s.STATUS.eq(br.com.wdc.petshop.domain.sale.SaleStatus.PAID.name()),
                        s.HAPPENED_AT.lt(next)));
        var lastActivity = DSL.greatest(DSL.cast(t.CREATED_AT, SQLDataType.LOCALDATE), DSL.cast(lastVisit,
                SQLDataType.LOCALDATE), DSL.cast(lastSale, SQLDataType.LOCALDATE));
        return DSL.when(t.BALANCE.lt(0), DSL.inline(CustomerSituation.DEBTOR.name()))
                .when(lastActivity.ge(since), DSL.inline(CustomerSituation.ACTIVE.name()))
                .otherwise(DSL.inline(CustomerSituation.INACTIVE.name()));
    }

    /** The name of the unit of the customer in row {@code t}. */
    static Field<String> unitNameOf(EnCustomer t) {
        var u = EN_UNIT.as("unit_name_u");
        return DSL.field(DSL.select(u.NAME)
                .from(u)
                .where(u.ID.eq(t.UNIT_ID)));
    }

    /** How many pets the customer in row {@code t} has. */
    static Field<Integer> petCountOf(EnCustomer t) {
        var p = EN_PET.as("pet_count_p");
        return DSL.field(DSL.selectCount()
                .from(p)
                .where(p.CUSTOMER_ID.eq(t.ID)));
    }

    /** A query from the customers does not bring a customer's pets with the pets' customer's pets again. */
    static void checkProjection(Customer projection) {
        for (var pet : projection.pets() == null ? List.<br.com.wdc.petshop.domain.pet.Pet>of() : projection.pets()) {
            if (pet != null && pet.customer() != null && pet.customer()
                    .pets() != null && !pet.customer()
                            .pets()
                            .isEmpty()) {
                throw new InvalidRequestException("The pets of a customer do not bring the customer's pets again");
            }
        }
    }

    /** The terms asked for, the tie broken by the key; by key when none is. */
    public static List<SortField<?>> orderingOf(EnCustomer t, Object criteria, QueryContext ctx) {
        var fields = new ArrayList<SortField<?>>();
        if (criteria instanceof CustomerCriteria customerCriteria) {
            var ambient = ctx.ambient(PetshopAmbient.class);
            for (var term : customerCriteria.orderBy()) {
                var descending = term.descending();
                fields.addAll(switch (term.field()) {
                case ID -> TextOrder.plain(t.ID, descending);
                case NAME -> TextOrder.of(t.NAME, ambient, descending);
                case CPF -> TextOrder.plain(t.CPF, descending);
                case PET_COUNT -> TextOrder.plain(petCountOf(t), descending);
                case UNIT_NAME -> TextOrder.of(unitNameOf(t), ambient, descending);
                case SITUATION -> TextOrder.plain(situationOf(t, ambient.day()), descending);
                case BALANCE -> TextOrder.plain(t.BALANCE, descending);
                case CREATED_AT -> TextOrder.plain(t.CREATED_AT, descending);
                });
            }
        }
        fields.add(t.ID.asc());
        return fields;
    }

    public static Condition applyConditions(JsonChildQueryBuilder<?, EnCustomer> cq) {
        if (cq.getCriteria() instanceof CustomerCriteria criteria) {
            return new ApplyConditions(cq.getChildTable(), cq.getCtx()).apply(criteria);
        }
        return DSL.noCondition();
    }

    public CustomerRepositoryImpl() {
        this(null);
    }

    private CustomerRepositoryImpl(PetshopAmbient ambient) {
        super(ambient);
    }

    @Override
    public CustomerRepository with(PetshopAmbient ambient) {
        return new CustomerRepositoryImpl(ambient);
    }

    @Override
    public List<CustomerReferral> referrals(CustomerCriteria criteria) {
        var t = EN_CUSTOMER;
        return dsl().select(t.REFERRED_BY, t.ID)
                .from(t)
                .where(new ApplyConditions(t, queryContext()).apply(criteria), t.REFERRED_BY.isNotNull())
                .orderBy(t.ID)
                .fetch(row -> new CustomerReferral(row.value1(), row.value2()));
    }

    @Override
    public List<Integer> countEach(List<CustomerCriteria> criteria) {
        var dsl = dsl();
        var context = queryContext(dsl);
        return countEach(dsl, EN_CUSTOMER, criteria.stream()
                .map(each -> new ApplyConditions(EN_CUSTOMER, context).apply(each))
                .toList());
    }

    @Override
    public int count(CustomerCriteria criteria) {
        return dsl().selectCount()
                .from(EN_CUSTOMER)
                .where(new ApplyConditions(EN_CUSTOMER, queryContext()).apply(criteria))
                .fetchOne()
                .value1();
    }

    @Override
    public List<Customer> fetch(CustomerCriteria criteria, int offset, int limit) {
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
    public Counted<Customer> fetchAndCount(CustomerCriteria criteria, int offset, int limit) {
        var queryLimit = RowCap.queryLimit(offset, limit);
        var projection = criteria != null && criteria.projection() != null ? criteria.projection() : newProjection();
        var counted = QUERY.withAmbient(ambient())
                .fetchAndCount(projection, (t, ctx) -> new ApplyConditions(t, ctx).apply(criteria),
                        (t, ctx) -> orderingOf(t, criteria, ctx), offset, queryLimit);
        RowCap.fetched(limit, counted.items());
        return counted;
    }

    @Override
    public boolean insert(Customer customer, Customer projection) {
        var dsl = dsl();
        if (customer.id() == null) {
            customer.withId(dsl.nextval(SQ_CUSTOMER));
        }
        var inserted = NewColumns.of(dsl, EN_CUSTOMER, customer, projection)
                .put(EN_CUSTOMER.ID, customer.id())
                .set(Customer::name, EN_CUSTOMER.NAME)
                .set(Customer::cpf, EN_CUSTOMER.CPF)
                .set(Customer::email, EN_CUSTOMER.EMAIL)
                .set(Customer::cep, EN_CUSTOMER.CEP)
                .set(Customer::address, EN_CUSTOMER.ADDRESS)
                .set(Customer::referredBy, EN_CUSTOMER.REFERRED_BY, Customer::id)
                // required, with no default of the column's: false and 0 when the bean has none
                .put(EN_CUSTOMER.MARKETING, Boolean.TRUE.equals(customer.marketing()))
                .put(EN_CUSTOMER.BALANCE, customer.balance() == null ? 0 : customer.balance())
                .set(Customer::createdAt, EN_CUSTOMER.CREATED_AT)
                .set(Customer::unit, EN_CUSTOMER.UNIT_ID, Unit::id)
                .execute() > 0;
        if (inserted) {
            OWNED_PHONES.insert(dsl, customer.id(), customer.phones(), CustomerRepositoryImpl::phoneRow);
        }
        return inserted;
    }

    @Override
    public boolean update(Customer newBean, Customer oldBean, Customer projection) {
        if (newBean == null) {
            throw new InvalidRequestException("update of Customer without the new state");
        }
        var id = requireKey(newBean.id(), "update of Customer");
        if (projection == null) {
            projection = newProjection();
            if (oldBean == null) {
                oldBean = new Customer();
            }
        }
        var dsl = dsl();
        var columns = ChangedColumns.of(dsl, EN_CUSTOMER, newBean, oldBean, projection);
        columns.set(Customer::name, EN_CUSTOMER.NAME);
        columns.set(Customer::cpf, EN_CUSTOMER.CPF);
        columns.set(Customer::email, EN_CUSTOMER.EMAIL);
        columns.set(Customer::cep, EN_CUSTOMER.CEP);
        columns.set(Customer::address, EN_CUSTOMER.ADDRESS);
        columns.set(c -> keyOf(c.referredBy()), EN_CUSTOMER.REFERRED_BY);
        columns.set(Customer::marketing, EN_CUSTOMER.MARKETING, v -> Boolean.TRUE.equals(v));
        columns.set(Customer::balance, EN_CUSTOMER.BALANCE, v -> v == null ? 0 : v);
        columns.set(Customer::createdAt, EN_CUSTOMER.CREATED_AT);
        columns.set(CustomerRepositoryImpl::unitOf, EN_CUSTOMER.UNIT_ID);
        var updated = columns.execute(EN_CUSTOMER.ID.eq(id));
        // the phones: rewritten when projected and changed
        if (columns.changed(CustomerRepositoryImpl::phonesOf)) {
            OWNED_PHONES.replace(dsl, id, newBean.phones(), CustomerRepositoryImpl::phoneRow);
            updated = true;
        }
        return updated;
    }

    /** Needs a criterion: none would take every customer. Takes the phones along. */
    @Override
    public int delete(CustomerCriteria criteria) {
        requireFilter("Customer", criteria);
        var dsl = dsl();
        var where = new ApplyConditions(EN_CUSTOMER, queryContext(dsl)).apply(criteria);
        OWNED_PHONES.deleteOf(dsl, DSL.select(EN_CUSTOMER.ID)
                .from(EN_CUSTOMER)
                .where(where));
        return dsl.deleteFrom(EN_CUSTOMER)
                .where(where)
                .execute();
    }

    private static Map<Field<?>, Object> phoneRow(CustomerPhone phone, Integer position) {
        return Map.of(EN_CUSTOMER_PHONE.PHONE, phone.phone());
    }

    private static List<String> phonesOf(Customer customer) {
        return customer.phones() == null ? null
                : customer.phones()
                        .stream()
                        .map(CustomerPhone::phone)
                        .toList();
    }

    private static Long keyOf(Customer customer) {
        return customer == null ? null : customer.id();
    }

    private static Long unitOf(Customer customer) {
        Unit unit = customer.unit();
        return unit == null ? null : unit.id();
    }

    static final class ApplyConditions {

        private final EnCustomer t;

        private final QueryContext ctx;

        ApplyConditions(EnCustomer t, QueryContext ctx) {
            this.t = t;
            this.ctx = ctx;
        }

        Condition apply(CustomerCriteria criteria) {
            if (criteria == null) {
                return DSL.noCondition();
            }
            var situation = criteria.situation();
            return CriterionTranslator.and(Arrays.asList(
                    CriterionTranslator.translate(this.t.ID, criteria.customerId()),
                    CriterionTranslator.translate(this.t.UNIT_ID, criteria.unitId()),
                    CriterionTranslator.translate(this.t.CPF, criteria.cpf()),
                    CriterionTranslator.translate(this.t.NAME, criteria.name()),
                    CriterionTranslator.translate(this.t.EMAIL, criteria.email()),
                    CriterionTranslator.translate(this.t.REFERRED_BY, criteria.referredBy()),
                    CriterionTranslator.translate(this.t.CREATED_AT, criteria.createdAt()),
                    CriterionTranslator.translate(this.t.BALANCE, criteria.balance()),
                    CriterionTranslator.translate(this.t.MARKETING, criteria.marketing()),
                    // the situation on the ambient's day: an expression, not a column
                    situation.isSet() ? CriterionTranslator.translate(situationOf(this.t, this.ctx.ambient(
                            PetshopAmbient.class)
                            .day()), situation, CustomerSituation::name) : DSL.noCondition(),
                    petSpecies(criteria),
                    search(criteria),
                    CriterionTranslator.anyOf(criteria.anyOf(), this::apply)));
        }

        /** A pet of theirs of the species. */
        private Condition petSpecies(CustomerCriteria criteria) {
            if (!criteria.hasPetSpeciesId()) {
                return DSL.noCondition();
            }
            var p = EN_PET.as(this.ctx.alias("cps"));
            return DSL.exists(DSL.selectOne()
                    .from(p)
                    .where(p.CUSTOMER_ID.eq(this.t.ID), CriterionTranslator.translate(p.SPECIES_ID, criteria
                            .petSpeciesId())));
        }

        /** Each word in the name, the CPF, the e-mail or a phone. */
        private Condition search(CustomerCriteria criteria) {
            return FoldedWords.of(criteria.search(), word -> {
                var p = EN_CUSTOMER_PHONE.as(this.ctx.alias("cph"));
                return List.of(
                        FoldedWords.containsFolded(this.t.NAME, word),
                        FoldedWords.containsFolded(this.t.CPF, word),
                        FoldedWords.containsFolded(this.t.EMAIL, word),
                        DSL.exists(DSL.selectOne()
                                .from(p)
                                .where(p.CUSTOMER_ID.eq(this.t.ID), FoldedWords.containsFolded(p.PHONE, word))));
            });
        }
    }
}

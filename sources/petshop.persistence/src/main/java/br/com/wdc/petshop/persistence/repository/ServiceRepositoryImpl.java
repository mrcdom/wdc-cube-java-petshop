package br.com.wdc.petshop.persistence.repository;

import static br.com.wdc.framework.jooq.Columns.orNull;
import static br.com.wdc.petshop.persistence.scheme.Sequences.SQ_SERVICE;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_SERVICE;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_SERVICE_PRICE;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_VISIT_SERVICE;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.jooq.Condition;
import org.jooq.Field;
import org.jooq.SortField;
import org.jooq.impl.DSL;

import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.repository.RowCap;
import br.com.wdc.framework.jooq.ChangedColumns;
import br.com.wdc.framework.jooq.CriterionTranslator;
import br.com.wdc.framework.jooq.JsonChildQueryBuilder;
import br.com.wdc.framework.jooq.JsonQuery;
import br.com.wdc.framework.jooq.JsonQueryBuilder;
import br.com.wdc.framework.jooq.NewColumns;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServiceCategory;
import br.com.wdc.petshop.domain.service.ServiceCriteria;
import br.com.wdc.petshop.domain.service.ServicePrice;
import br.com.wdc.petshop.domain.service.ServiceRepository;
import br.com.wdc.petshop.persistence.scheme.tables.EnService;
import br.com.wdc.petshop.persistence.scheme.tables.EnServicePrice;

/** The services over jOOQ: the name translated, the prices an owned child list (by size); by key. */
public class ServiceRepositoryImpl extends AmbientRepositoryImpl implements ServiceRepository {

    static TranslatedColumns nameOf(EnService t) {
        return new TranslatedColumns(t.NAME, t.NAME_PT, t.NAME_IT);
    }

    // @formatter:off
    /** A service's prices, in the sizes' order. */
    static final JsonQuery<ServicePrice, EnServicePrice> PRICES = new JsonQueryBuilder<ServicePrice, EnServicePrice>()
            .setAlias("spr")
            .setBeanFactory(ServicePrice::new)
            .setTableFactory(EN_SERVICE_PRICE::as)
            .setDSLContextSupplier(ServiceRepositoryImpl::dsl)
            .setOrdering((t, _) -> List.of(DSL.decode()
                    .value(t.SIZE)
                    .when("S", DSL.inline(1))
                    .when("M", DSL.inline(2))
                    .when("L", DSL.inline(3))
                    .otherwise(DSL.inline(4))
                    .asc()))
            .addEnm("size",  p -> p.size(),  (p, v) -> p.withSize(v),  AnimalSize.class, AnimalSize::valueOf, t -> t.SIZE)
            .addI32("cents", p -> p.cents(), (p, v) -> p.withCents(v), t -> t.CENTS)
            .build();

    public static final JsonQuery<Service, EnService> QUERY = new JsonQueryBuilder<Service, EnService>()
            .setAlias("sv")
            .setBeanFactory(Service::new)
            .setTableFactory(EN_SERVICE::as)
            .setDSLContextSupplier(ServiceRepositoryImpl::dsl)
            .setOrdering(ServiceRepositoryImpl::orderingOf)
            .addI64("id",       s -> s.id(),       (s, v) -> s.withId(v),       t -> t.ID)
            .addEnm("category", s -> s.category(), (s, v) -> s.withCategory(v), ServiceCategory.class, ServiceCategory::valueOf, t -> t.CATEGORY)
            .addStr("name",     s -> s.name(),     (s, v) -> s.withName(v),     (t, ctx) -> nameOf(t).read(ctx))
            .addI32("minutes",  s -> s.minutes(),  (s, v) -> s.withMinutes(v),  t -> t.MINUTES)
            .addStr("color",    s -> s.color(),    (s, v) -> s.withColor(v),    t -> t.COLOR)
            .lazy(qb -> qb
                    .addBeanListField("prices", s -> s.prices(), (s, v) -> s.withPrices(v), PRICES,
                            cq -> cq.where()
                                    .and(cq.getChildTable().SERVICE_ID.eq(cq.getSuperTable().ID))))
            .build();
    // @formatter:on

    private static final OwnedChildren<org.jooq.Record> OWNED_PRICES = new OwnedChildren<>(EN_SERVICE_PRICE,
            EN_SERVICE_PRICE.SERVICE_ID);

    public static List<SortField<?>> orderingOf(EnService t, Object criteria) {
        return List.of(t.ID.asc());
    }

    public static Condition applyConditions(JsonChildQueryBuilder<?, EnService> cq) {
        if (cq.getCriteria() instanceof ServiceCriteria criteria) {
            return new ApplyConditions(cq.getChildTable()).apply(criteria);
        }
        return DSL.noCondition();
    }

    public ServiceRepositoryImpl() {
        this(null);
    }

    private ServiceRepositoryImpl(PetshopAmbient ambient) {
        super(ambient);
    }

    @Override
    public ServiceRepository with(PetshopAmbient ambient) {
        return new ServiceRepositoryImpl(ambient);
    }

    @Override
    public int count(ServiceCriteria criteria) {
        return dsl().selectCount()
                .from(EN_SERVICE)
                .where(new ApplyConditions(EN_SERVICE).apply(criteria))
                .fetchOne()
                .value1();
    }

    @Override
    public List<Service> fetch(ServiceCriteria criteria, int offset, int limit) {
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
    public boolean insert(Service service, Service projection) {
        var dsl = dsl();
        if (service.id() == null) {
            service.withId(dsl.nextval(SQ_SERVICE));
        }
        var inserted = NewColumns.of(dsl, EN_SERVICE, service, projection)
                .put(EN_SERVICE.ID, service.id())
                .set(Service::category, EN_SERVICE.CATEGORY, orNull(Enum::name))
                .setAll(Service::name, v -> nameOf(EN_SERVICE).write(v, true, ambient()))
                .set(Service::minutes, EN_SERVICE.MINUTES)
                // its own color, else its category's
                .put(EN_SERVICE.COLOR, Objects.requireNonNullElseGet(service.color(), () -> service.category() == null
                        ? null
                        : service.category()
                                .color()))
                .execute() > 0;
        if (inserted) {
            OWNED_PRICES.insert(dsl, service.id(), service.prices(), ServiceRepositoryImpl::priceRow);
        }
        return inserted;
    }

    @Override
    public boolean update(Service newBean, Service oldBean, Service projection) {
        if (newBean == null) {
            throw new InvalidRequestException("update of Service without the new state");
        }
        var id = requireKey(newBean.id(), "update of Service");
        if (projection == null) {
            projection = newProjection();
            if (oldBean == null) {
                oldBean = new Service();
            }
        }
        var dsl = dsl();
        var columns = ChangedColumns.of(dsl, EN_SERVICE, newBean, oldBean, projection);
        columns.set(Service::category, EN_SERVICE.CATEGORY, orNull(Enum::name));
        columns.setAll(Service::name, v -> nameOf(EN_SERVICE).write(v, false, ambient()));
        columns.set(Service::minutes, EN_SERVICE.MINUTES);
        columns.set(Service::color, EN_SERVICE.COLOR);
        var updated = columns.execute(EN_SERVICE.ID.eq(id));
        if (columns.changed(ServiceRepositoryImpl::pricesOf)) {
            OWNED_PRICES.replace(dsl, id, newBean.prices(), ServiceRepositoryImpl::priceRow);
            updated = true;
        }
        return updated;
    }

    /** Needs a criterion; keeps a service a visit uses (the visit would lose its line). */
    @Override
    public int delete(ServiceCriteria criteria) {
        requireFilter("Service", criteria);
        var dsl = dsl();
        var where = new ApplyConditions(EN_SERVICE).apply(criteria);
        var used = DSL.exists(DSL.selectOne()
                .from(EN_VISIT_SERVICE)
                .where(EN_VISIT_SERVICE.SERVICE_ID.eq(EN_SERVICE.ID)));
        if (dsl.fetchExists(DSL.selectOne()
                .from(EN_SERVICE)
                .where(where, used))) {
            throw new InvalidRequestException("delete of Service used by a visit");
        }
        OWNED_PRICES.deleteOf(dsl, DSL.select(EN_SERVICE.ID)
                .from(EN_SERVICE)
                .where(where));
        return dsl.deleteFrom(EN_SERVICE)
                .where(where)
                .execute();
    }

    private static Map<Field<?>, Object> priceRow(ServicePrice price, Integer position) {
        return Map.of(EN_SERVICE_PRICE.SIZE, price.size()
                .name(), EN_SERVICE_PRICE.CENTS, price.cents());
    }

    private static List<String> pricesOf(Service service) {
        return service.prices() == null ? null
                : service.prices()
                        .stream()
                        .map(p -> p.size() + "=" + p.cents())
                        .toList();
    }

    static final class ApplyConditions {

        private final EnService t;

        ApplyConditions(EnService t) {
            this.t = t;
        }

        Condition apply(ServiceCriteria criteria) {
            if (criteria == null) {
                return DSL.noCondition();
            }
            return CriterionTranslator.and(Arrays.asList(
                    CriterionTranslator.translate(this.t.ID, criteria.serviceId()),
                    CriterionTranslator.translate(this.t.CATEGORY, criteria.category(), ServiceCategory::name),
                    CriterionTranslator.anyOf(criteria.anyOf(), this::apply)));
        }
    }
}

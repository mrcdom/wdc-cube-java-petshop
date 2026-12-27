package br.com.wdc.petshop.persistence.repository;

import static br.com.wdc.petshop.persistence.scheme.Sequences.SQ_VACCINE;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_VACCINE;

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
import br.com.wdc.framework.jooq.QueryContext;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.vaccine.Vaccine;
import br.com.wdc.petshop.domain.vaccine.VaccineCriteria;
import br.com.wdc.petshop.domain.vaccine.VaccineRepository;
import br.com.wdc.petshop.persistence.scheme.tables.EnVaccine;

/** The vaccines over jOOQ: the name translated; by key, or the most recent first. */
public class VaccineRepositoryImpl extends AmbientRepositoryImpl implements VaccineRepository {

    static TranslatedColumns nameOf(EnVaccine t) {
        return new TranslatedColumns(t.NAME, t.NAME_PT, t.NAME_IT);
    }

    // @formatter:off
    public static final JsonQuery<Vaccine, EnVaccine> QUERY = new JsonQueryBuilder<Vaccine, EnVaccine>()
            .setAlias("va")
            .setBeanFactory(Vaccine::new)
            .setTableFactory(EN_VACCINE::as)
            .setDSLContextSupplier(VaccineRepositoryImpl::dsl)
            .setOrdering(VaccineRepositoryImpl::orderingOf)
            .addI64("id",    v -> v.id(),    (v, x) -> v.withId(x),    t -> t.ID)
            .addStr("name",  v -> v.name(),  (v, x) -> v.withName(x),  (t, ctx) -> nameOf(t).read(ctx))
            .addDay("date",  v -> v.date(),  (v, x) -> v.withDate(x),  t -> t.APPLIED_ON)
            .addStr("batch", v -> v.batch(), (v, x) -> v.withBatch(x), t -> t.BATCH)
            .addDay("next",  v -> v.next(),  (v, x) -> v.withNext(x),  t -> t.NEXT_DOSE)
            .lazy(qb -> qb
                    .addBeanField("pet", v -> v.pet(), (v, x) -> v.withPet(x), PetRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().PET_ID))
                                    .and(PetRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.PET_ID)))
            .build();
    // @formatter:on

    public static List<SortField<?>> orderingOf(EnVaccine t, Object criteria) {
        if (criteria instanceof VaccineCriteria vaccineCriteria
                && vaccineCriteria.orderBy() == VaccineCriteria.OrderBy.MOST_RECENT_FIRST) {
            return List.of(t.APPLIED_ON.desc(), t.ID.asc());
        }
        return List.of(t.ID.asc());
    }

    public static Condition applyConditions(JsonChildQueryBuilder<?, EnVaccine> cq) {
        if (cq.getCriteria() instanceof VaccineCriteria criteria) {
            return new ApplyConditions(cq.getChildTable(), cq.getCtx()).apply(criteria);
        }
        return DSL.noCondition();
    }

    public VaccineRepositoryImpl() {
        this(null);
    }

    private VaccineRepositoryImpl(PetshopAmbient ambient) {
        super(ambient);
    }

    @Override
    public VaccineRepository with(PetshopAmbient ambient) {
        return new VaccineRepositoryImpl(ambient);
    }

    @Override
    public int count(VaccineCriteria criteria) {
        return dsl().selectCount()
                .from(EN_VACCINE)
                .where(new ApplyConditions(EN_VACCINE, queryContext()).apply(criteria))
                .fetchOne()
                .value1();
    }

    @Override
    public List<Vaccine> fetch(VaccineCriteria criteria, int offset, int limit) {
        var queryLimit = RowCap.queryLimit(offset, limit);
        var projection = criteria != null && criteria.projection() != null ? criteria.projection() : newProjection();
        return RowCap.fetched(limit, QUERY.withAmbient(ambient())
                .fetchToList(projection, (t, q, ctx) -> {
                    var step = q.where(new ApplyConditions(t, ctx).apply(criteria));
                    step.orderBy(orderingOf(t, criteria));
                    step.limit(queryLimit);
                    if (offset > 0) {
                        step.offset(offset);
                    }
                }));
    }

    @Override
    public boolean insert(Vaccine vaccine) {
        var dsl = dsl();
        if (vaccine.id() == null) {
            vaccine.withId(dsl.nextval(SQ_VACCINE));
        }
        return dsl.insertInto(EN_VACCINE)
                .set(EN_VACCINE.ID, vaccine.id())
                .set(EN_VACCINE.PET_ID, petIdOf(vaccine))
                .set(nameOf(EN_VACCINE).write(vaccine.name(), true, ambient()))
                .set(EN_VACCINE.APPLIED_ON, vaccine.date())
                .set(EN_VACCINE.BATCH, vaccine.batch())
                .set(EN_VACCINE.NEXT_DOSE, vaccine.next())
                .execute() > 0;
    }

    @Override
    public boolean update(Vaccine newBean, Vaccine oldBean, Vaccine projection) {
        if (newBean == null) {
            throw new InvalidRequestException("update of Vaccine without the new state");
        }
        var id = requireKey(newBean.id(), "update of Vaccine");
        if (projection == null) {
            projection = newProjection();
            if (oldBean == null) {
                oldBean = new Vaccine();
            }
        }
        var step = dsl().update(EN_VACCINE)
                .set(EN_VACCINE.ID, id);
        var changes = false;
        if (Repository.changed(newBean, oldBean, projection, VaccineRepositoryImpl::petIdOf)) {
            step.set(EN_VACCINE.PET_ID, petIdOf(newBean));
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Vaccine::name)) {
            step.set(nameOf(EN_VACCINE).write(newBean.name(), false, ambient()));
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Vaccine::date)) {
            step.set(EN_VACCINE.APPLIED_ON, newBean.date());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Vaccine::batch)) {
            step.set(EN_VACCINE.BATCH, newBean.batch());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Vaccine::next)) {
            step.set(EN_VACCINE.NEXT_DOSE, newBean.next());
            changes = true;
        }
        return changes && step.where(EN_VACCINE.ID.eq(id))
                .execute() > 0;
    }

    @Override
    public int delete(VaccineCriteria criteria) {
        requireFilter("Vaccine", criteria);
        return dsl().deleteFrom(EN_VACCINE)
                .where(new ApplyConditions(EN_VACCINE, queryContext()).apply(criteria))
                .execute();
    }

    private static Long petIdOf(Vaccine vaccine) {
        Pet pet = vaccine.pet();
        return pet == null ? null : pet.id();
    }

    static final class ApplyConditions {

        private final EnVaccine t;

        private final QueryContext ctx;

        ApplyConditions(EnVaccine t, QueryContext ctx) {
            this.t = t;
            this.ctx = ctx;
        }

        Condition apply(VaccineCriteria criteria) {
            if (criteria == null) {
                return DSL.noCondition();
            }
            return CriterionTranslator.and(Arrays.asList(
                    CriterionTranslator.translate(this.t.ID, criteria.vaccineId()),
                    CriterionTranslator.translate(this.t.PET_ID, criteria.petId()),
                    CriterionTranslator.translate(this.t.APPLIED_ON, criteria.date()),
                    CriterionTranslator.translate(this.t.NEXT_DOSE, criteria.next()),
                    CriterionTranslator.anyOf(criteria.anyOf(), this::apply)));
        }
    }
}

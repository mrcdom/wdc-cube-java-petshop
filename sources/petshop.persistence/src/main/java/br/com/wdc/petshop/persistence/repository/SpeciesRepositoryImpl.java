package br.com.wdc.petshop.persistence.repository;

import static br.com.wdc.petshop.persistence.scheme.Tables.EN_BREED;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_PET;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_SPECIES;

import java.util.Arrays;
import java.util.List;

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
import br.com.wdc.framework.jooq.QueryContext;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.species.Species;
import br.com.wdc.petshop.domain.species.SpeciesCriteria;
import br.com.wdc.petshop.domain.species.SpeciesRepository;
import br.com.wdc.petshop.persistence.scheme.tables.EnSpecies;

/** The species over jOOQ: a text key, the order they were made in ({@code POS}), a translated name. */
public class SpeciesRepositoryImpl extends AmbientRepositoryImpl implements SpeciesRepository {

    static TranslatedColumns nameOf(EnSpecies t) {
        return new TranslatedColumns(t.NAME, t.NAME_PT, t.NAME_IT);
    }

    // @formatter:off
    public static final JsonQuery<Species, EnSpecies> QUERY = new JsonQueryBuilder<Species, EnSpecies>()
            .setAlias("sp")
            .setBeanFactory(Species::new)
            .setTableFactory(EN_SPECIES::as)
            .setDSLContextSupplier(SpeciesRepositoryImpl::dsl)
            .setOrdering(SpeciesRepositoryImpl::orderingOf)
            .addStr("id",   s -> s.id(),   (s, v) -> s.withId(v),   t -> t.ID)
            .addStr("name", s -> s.name(), (s, v) -> s.withName(v), (t, ctx) -> nameOf(t).read(ctx))
            // derived, read-only
            .addI32("breedCount", s -> s.breedCount(), (s, v) -> s.withBreedCount(v), t -> breedCountOf(t))
            .addI32("petCount", s -> s.petCount(), (s, v) -> s.withPetCount(v), t -> petCountOf(t))
            .lazy(qb -> qb
                    // its breeds, by key
                    .addBeanListField("breeds", s -> s.breeds(), (s, v) -> s.withBreeds(v), BreedRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().SPECIES_ID.eq(cq.getSuperTable().ID))
                                    .and(BreedRepositoryImpl.applyConditions(cq))))
            .build();
    // @formatter:on

    /** How many breeds the species in row {@code t} has. */
    static Field<Integer> breedCountOf(EnSpecies t) {
        var b = EN_BREED.as("species_count_b");
        return DSL.field(DSL.selectCount()
                .from(b)
                .where(b.SPECIES_ID.eq(t.ID)));
    }

    /** How many pets the species in row {@code t} has. */
    static Field<Integer> petCountOf(EnSpecies t) {
        var p = EN_PET.as("species_count_p");
        return DSL.field(DSL.selectCount()
                .from(p)
                .where(p.SPECIES_ID.eq(t.ID)));
    }

    /** No ordering is provisioned: the order they were made in. */
    public static List<SortField<?>> orderingOf(EnSpecies t, Object criteria) {
        return List.of(t.POS.asc());
    }

    /** The conditions of a child collection of species, as another repository reads them. */
    public static Condition applyConditions(JsonChildQueryBuilder<?, EnSpecies> cq) {
        if (cq.getCriteria() instanceof SpeciesCriteria criteria) {
            return new ApplyConditions(cq.getChildTable(), cq.getCtx()).apply(criteria);
        }
        return DSL.noCondition();
    }

    public SpeciesRepositoryImpl() {
        this(null);
    }

    private SpeciesRepositoryImpl(PetshopAmbient ambient) {
        super(ambient);
    }

    @Override
    public SpeciesRepository with(PetshopAmbient ambient) {
        return new SpeciesRepositoryImpl(ambient);
    }

    @Override
    public int count(SpeciesCriteria criteria) {
        return dsl().selectCount()
                .from(EN_SPECIES)
                .where(new ApplyConditions(EN_SPECIES, queryContext()).apply(criteria))
                .fetchOne()
                .value1();
    }

    @Override
    public List<Species> fetch(SpeciesCriteria criteria, int offset, int limit) {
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
    public boolean insert(Species species, Species projection) {
        var id = requireKey(species.id(), "insert of Species");
        return NewColumns.of(dsl(), EN_SPECIES, species, projection)
                .put(EN_SPECIES.ID, id)
                .setAll(Species::name, name -> nameOf(EN_SPECIES).write(name, true, ambient()))
                .execute() > 0;
    }

    @Override
    public boolean update(Species newBean, Species oldBean, Species projection) {
        if (newBean == null) {
            throw new InvalidRequestException("update of Species without the new state");
        }
        var id = requireKey(newBean.id(), "update of Species");
        if (projection == null) {
            projection = newProjection();
            if (oldBean == null) {
                oldBean = new Species();
            }
        }
        var columns = ChangedColumns.of(dsl(), EN_SPECIES, newBean, oldBean, projection);
        columns.setAll(Species::name, v -> nameOf(EN_SPECIES).write(v, false, ambient()));
        return columns.execute(EN_SPECIES.ID.eq(id));
    }

    /** Names its species by key: {@code speciesId}. */
    @Override
    public int delete(SpeciesCriteria criteria) {
        if (criteria == null || !criteria.hasSpeciesId()) {
            throw new InvalidRequestException("delete of Species without the key (speciesId)");
        }
        return dsl().deleteFrom(EN_SPECIES)
                .where(new ApplyConditions(EN_SPECIES, queryContext()).apply(criteria))
                .execute();
    }

    static final class ApplyConditions {

        private final EnSpecies t;

        private final QueryContext ctx;

        ApplyConditions(EnSpecies t, QueryContext ctx) {
            this.t = t;
            this.ctx = ctx;
        }

        Condition apply(SpeciesCriteria criteria) {
            if (criteria == null) {
                return DSL.noCondition();
            }
            return CriterionTranslator.and(Arrays.asList(
                    CriterionTranslator.translate(this.t.ID, criteria.speciesId()),
                    CriterionTranslator.translate(nameOf(this.t).read(this.ctx), criteria.name()),
                    CriterionTranslator.anyOf(criteria.anyOf(), this::apply)));
        }
    }

}

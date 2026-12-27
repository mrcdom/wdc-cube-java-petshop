package br.com.wdc.petshop.persistence.repository;

import static br.com.wdc.petshop.persistence.scheme.Sequences.SQ_BREED;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_BREED;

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
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.breed.Breed;
import br.com.wdc.petshop.domain.breed.BreedCriteria;
import br.com.wdc.petshop.domain.breed.BreedRepository;
import br.com.wdc.petshop.domain.species.Species;
import br.com.wdc.petshop.persistence.scheme.tables.EnBreed;

/** The breeds over jOOQ: the group and the name translated; by key. */
public class BreedRepositoryImpl extends AmbientRepositoryImpl implements BreedRepository {

    static TranslatedColumns groupOf(EnBreed t) {
        return new TranslatedColumns(t.BREED_GROUP, t.BREED_GROUP_PT, t.BREED_GROUP_IT);
    }

    static TranslatedColumns nameOf(EnBreed t) {
        return new TranslatedColumns(t.NAME, t.NAME_PT, t.NAME_IT);
    }

    // @formatter:off
    public static final JsonQuery<Breed, EnBreed> QUERY = new JsonQueryBuilder<Breed, EnBreed>()
            .setAlias("br")
            .setBeanFactory(Breed::new)
            .setTableFactory(EN_BREED::as)
            .setDSLContextSupplier(BreedRepositoryImpl::dsl)
            .setOrdering(BreedRepositoryImpl::orderingOf)
            .addI64("id",    b -> b.id(),    (b, v) -> b.withId(v),    t -> t.ID)
            .addStr("group", b -> b.group(), (b, v) -> b.withGroup(v), (t, ctx) -> groupOf(t).read(ctx))
            .addStr("name",  b -> b.name(),  (b, v) -> b.withName(v),  (t, ctx) -> nameOf(t).read(ctx))
            .addEnm("size",  b -> b.size(),  (b, v) -> b.withSize(v),  AnimalSize.class, AnimalSize::valueOf, t -> t.SIZE)
            .lazy(qb -> qb
                    // its species: the key from SPECIES_ID, the rest when asked for
                    .addBeanField("species", b -> b.species(), (b, v) -> b.withSpecies(v), SpeciesRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().SPECIES_ID))
                                    .and(SpeciesRepositoryImpl.applyConditions(cq)),
                            key -> key.addStr("id", t -> t.SPECIES_ID)))
            .build();
    // @formatter:on

    /** No ordering is provisioned: by key. */
    public static List<SortField<?>> orderingOf(EnBreed t, Object criteria) {
        return List.of(t.ID.asc());
    }

    /** The conditions of a child collection of breeds, as another repository reads them. */
    public static Condition applyConditions(JsonChildQueryBuilder<?, EnBreed> cq) {
        if (cq.getCriteria() instanceof BreedCriteria criteria) {
            return new ApplyConditions(cq.getChildTable(), cq.getCtx()).apply(criteria);
        }
        return DSL.noCondition();
    }

    public BreedRepositoryImpl() {
        this(null);
    }

    private BreedRepositoryImpl(PetshopAmbient ambient) {
        super(ambient);
    }

    @Override
    public BreedRepository with(PetshopAmbient ambient) {
        return new BreedRepositoryImpl(ambient);
    }

    @Override
    public int count(BreedCriteria criteria) {
        return dsl().selectCount()
                .from(EN_BREED)
                .where(new ApplyConditions(EN_BREED, queryContext()).apply(criteria))
                .fetchOne()
                .value1();
    }

    @Override
    public List<Breed> fetch(BreedCriteria criteria, int offset, int limit) {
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
    public boolean insert(Breed breed) {
        var dsl = dsl();
        if (breed.id() == null) {
            breed.withId(dsl.nextval(SQ_BREED));
        }
        return dsl.insertInto(EN_BREED)
                .set(EN_BREED.ID, breed.id())
                .set(EN_BREED.SPECIES_ID, breed.species() != null ? breed.species()
                        .id() : null)
                .set(groupOf(EN_BREED).write(breed.group(), true, ambient()))
                .set(nameOf(EN_BREED).write(breed.name(), true, ambient()))
                .set(EN_BREED.SIZE, breed.size() != null ? breed.size()
                        .name() : null)
                .execute() > 0;
    }

    @Override
    public boolean update(Breed newBean, Breed oldBean, Breed projection) {
        if (newBean == null) {
            throw new InvalidRequestException("update of Breed without the new state");
        }
        var id = requireKey(newBean.id(), "update of Breed");
        if (projection == null) {
            projection = newProjection();
            if (oldBean == null) {
                oldBean = new Breed();
            }
        }
        var step = dsl().update(EN_BREED)
                .set(EN_BREED.ID, id);
        var changes = false;
        if (Repository.changed(newBean, oldBean, projection, BreedRepositoryImpl::speciesIdOf)) {
            step.set(EN_BREED.SPECIES_ID, speciesIdOf(newBean));
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Breed::group)) {
            step.set(groupOf(EN_BREED).write(newBean.group(), false, ambient()));
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Breed::name)) {
            step.set(nameOf(EN_BREED).write(newBean.name(), false, ambient()));
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Breed::size)) {
            step.set(EN_BREED.SIZE, newBean.size() != null ? newBean.size()
                    .name() : null);
            changes = true;
        }
        return changes && step.where(EN_BREED.ID.eq(id))
                .execute() > 0;
    }

    /** Names its breed by key: {@code breedId}. */
    @Override
    public int delete(BreedCriteria criteria) {
        if (criteria == null || !criteria.hasBreedId()) {
            throw new InvalidRequestException("delete of Breed without the key (breedId)");
        }
        return dsl().deleteFrom(EN_BREED)
                .where(new ApplyConditions(EN_BREED, queryContext()).apply(criteria))
                .execute();
    }

    private static String speciesIdOf(Breed breed) {
        Species species = breed.species();
        return species == null ? null : species.id();
    }

    static final class ApplyConditions {

        private final EnBreed t;

        private final QueryContext ctx;

        ApplyConditions(EnBreed t, QueryContext ctx) {
            this.t = t;
            this.ctx = ctx;
        }

        Condition apply(BreedCriteria criteria) {
            if (criteria == null) {
                return DSL.noCondition();
            }
            return CriterionTranslator.and(Arrays.asList(
                    CriterionTranslator.translate(this.t.ID, criteria.breedId()),
                    CriterionTranslator.translate(this.t.SPECIES_ID, criteria.speciesId()),
                    CriterionTranslator.translate(groupOf(this.t).read(this.ctx), criteria.group()),
                    CriterionTranslator.translate(nameOf(this.t).read(this.ctx), criteria.name()),
                    CriterionTranslator.anyOf(criteria.anyOf(), this::apply)));
        }
    }
}

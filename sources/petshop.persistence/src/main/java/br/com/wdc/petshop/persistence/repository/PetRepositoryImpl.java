package br.com.wdc.petshop.persistence.repository;

import static br.com.wdc.petshop.persistence.scheme.Sequences.SQ_PET;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_BREED;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_CUSTOMER;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_PET;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_PET_PHOTO;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_PET_WEIGHT;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_SPECIES;

import java.util.ArrayList;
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
import br.com.wdc.framework.jooq.QueryContext;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetCriteria;
import br.com.wdc.petshop.domain.pet.PetPhoto;
import br.com.wdc.petshop.domain.pet.PetRepository;
import br.com.wdc.petshop.domain.pet.PetSex;
import br.com.wdc.petshop.domain.pet.PetWeight;
import br.com.wdc.petshop.persistence.scheme.tables.EnPet;
import br.com.wdc.petshop.persistence.scheme.tables.EnPetPhoto;
import br.com.wdc.petshop.persistence.scheme.tables.EnPetWeight;

/**
 * The pets over jOOQ: the coat and the allergies translated, the weighings an owned child list; by key (the list
 * orders in the service).
 */
public class PetRepositoryImpl extends AmbientRepositoryImpl implements PetRepository {

    static TranslatedColumns coatOf(EnPet t) {
        return new TranslatedColumns(t.COAT, t.COAT_PT, t.COAT_IT);
    }

    static TranslatedColumns allergiesOf(EnPet t) {
        return new TranslatedColumns(t.ALLERGIES, t.ALLERGIES_PT, t.ALLERGIES_IT);
    }

    // @formatter:off
    /** A pet's weighings, in their order. */
    static final JsonQuery<PetWeight, EnPetWeight> WEIGHTS = new JsonQueryBuilder<PetWeight, EnPetWeight>()
            .setAlias("pw")
            .setBeanFactory(PetWeight::new)
            .setTableFactory(EN_PET_WEIGHT::as)
            .setDSLContextSupplier(PetRepositoryImpl::dsl)
            .setOrdering((t, _) -> List.of(t.POSITION.asc()))
            .addI32("position", w -> w.position(), (w, v) -> w.withPosition(v), t -> t.POSITION)
            .addDay("date",     w -> w.date(),     (w, v) -> w.withDate(v),     t -> t.WEIGHED_ON)
            .addI32("grams",    w -> w.grams(),    (w, v) -> w.withGrams(v),    t -> t.GRAMS)
            .build();

    /** A pet's photos, in order. */
    static final JsonQuery<PetPhoto, EnPetPhoto> PHOTOS = new JsonQueryBuilder<PetPhoto, EnPetPhoto>()
            .setAlias("pph")
            .setBeanFactory(PetPhoto::new)
            .setTableFactory(EN_PET_PHOTO::as)
            .setDSLContextSupplier(PetRepositoryImpl::dsl)
            .setOrdering((t, _) -> List.of(t.POSITION.asc()))
            .addI32("position", f -> f.position(), (f, v) -> f.withPosition(v), t -> t.POSITION)
            .lazy(qb -> qb
                    .addBeanField("file", f -> f.file(), (f, v) -> f.withFile(v), FileRecordRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().FILE_ID))
                                    .and(FileRecordRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.FILE_ID)))
            .build();

    public static final JsonQuery<Pet, EnPet> QUERY = new JsonQueryBuilder<Pet, EnPet>()
            .setAlias("pe")
            .setBeanFactory(Pet::new)
            .setTableFactory(EN_PET::as)
            .setDSLContextSupplier(PetRepositoryImpl::dsl)
            .setOrdering(PetRepositoryImpl::orderingOf)
            .addI64("id",        p -> p.id(),        (p, v) -> p.withId(v),        t -> t.ID)
            .addStr("name",      p -> p.name(),      (p, v) -> p.withName(v),      t -> t.NAME)
            .addEnm("size",      p -> p.size(),      (p, v) -> p.withSize(v),      AnimalSize.class, AnimalSize::valueOf, t -> t.SIZE)
            .addEnm("sex",       p -> p.sex(),       (p, v) -> p.withSex(v),       PetSex.class, PetSex::valueOf, t -> t.SEX)
            .addStr("coat",      p -> p.coat(),      (p, v) -> p.withCoat(v),      (t, ctx) -> coatOf(t).read(ctx))
            .addDay("birth",     p -> p.birth(),     (p, v) -> p.withBirth(v),     t -> t.BIRTH)
            .addBit("neutered",  p -> p.neutered(),  (p, v) -> p.withNeutered(v),  t -> t.NEUTERED)
            .addStr("allergies", p -> p.allergies(), (p, v) -> p.withAllergies(v), (t, ctx) -> allergiesOf(t).read(ctx))
            .lazy(qb -> qb
                    .addBeanField("customer", p -> p.customer(), (p, v) -> p.withCustomer(v), CustomerRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().CUSTOMER_ID))
                                    .and(CustomerRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.CUSTOMER_ID))
                    .addBeanField("species", p -> p.species(), (p, v) -> p.withSpecies(v), SpeciesRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().SPECIES_ID))
                                    .and(SpeciesRepositoryImpl.applyConditions(cq)),
                            key -> key.addStr("id", t -> t.SPECIES_ID))
                    .addBeanField("breed", p -> p.breed(), (p, v) -> p.withBreed(v), BreedRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().BREED_ID))
                                    .and(BreedRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.BREED_ID))
                    .addBeanField("father", p -> p.father(), (p, v) -> p.withFather(v), PetRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().FATHER_ID))
                                    .and(PetRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.FATHER_ID))
                    .addBeanField("mother", p -> p.mother(), (p, v) -> p.withMother(v), PetRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().MOTHER_ID))
                                    .and(PetRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.MOTHER_ID))
                    .addBeanListField("weights", p -> p.weights(), (p, v) -> p.withWeights(v), WEIGHTS,
                            cq -> cq.where()
                                    .and(cq.getChildTable().PET_ID.eq(cq.getSuperTable().ID)))
                    .addBeanListField("photos", p -> p.photos(), (p, v) -> p.withPhotos(v), PHOTOS,
                            cq -> cq.where()
                                    .and(cq.getChildTable().PET_ID.eq(cq.getSuperTable().ID)))
                    .addBeanField("mainPhoto", p -> p.mainPhoto(), (p, v) -> p.withMainPhoto(v), FileRecordRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().MAIN_PHOTO_ID))
                                    .and(FileRecordRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.MAIN_PHOTO_ID))
                    .addBeanListField("vaccines", p -> p.vaccines(), (p, v) -> p.withVaccines(v), VaccineRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().PET_ID.eq(cq.getSuperTable().ID))
                                    .and(VaccineRepositoryImpl.applyConditions(cq)))
                    .addBeanListField("medicalNotes", p -> p.medicalNotes(), (p, v) -> p.withMedicalNotes(v), MedicalNoteRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().PET_ID.eq(cq.getSuperTable().ID))
                                    .and(MedicalNoteRepositoryImpl.applyConditions(cq))))
            .build();
    // @formatter:on

    /** The photos a pet owns. */
    private static final OwnedChildren<org.jooq.Record> OWNED_PHOTOS = new OwnedChildren<>(EN_PET_PHOTO,
            EN_PET_PHOTO.PET_ID, EN_PET_PHOTO.POSITION);

    private static Map<Field<?>, Object> photoRow(PetPhoto photo, Integer position) {
        return Map.of(EN_PET_PHOTO.FILE_ID, photo.file()
                .id());
    }

    private static List<Long> photoIdsOf(Pet pet) {
        return pet.photos() == null ? null : pet.photos()
                .stream()
                .map(f -> idOf(f.file()))
                .toList();
    }

    /** The weighings a pet owns. */
    private static final OwnedChildren<org.jooq.Record> OWNED_WEIGHTS = new OwnedChildren<>(EN_PET_WEIGHT,
            EN_PET_WEIGHT.PET_ID, EN_PET_WEIGHT.POSITION);

    /** The terms asked for, the tie broken by the key; by key when none is. */
    public static List<SortField<?>> orderingOf(EnPet t, Object criteria, QueryContext ctx) {
        var fields = new ArrayList<SortField<?>>();
        if (criteria instanceof PetCriteria petCriteria) {
            var ambient = ctx.ambient(PetshopAmbient.class);
            for (var term : petCriteria.orderBy()) {
                var descending = term.descending();
                fields.addAll(switch (term.field()) {
                case ID -> TextOrder.plain(t.ID, descending);
                case NAME -> TextOrder.of(t.NAME, ambient, descending);
                case CUSTOMER_NAME -> TextOrder.of(customerNameOf(t, ctx), ambient, descending);
                case SPECIES_NAME -> TextOrder.of(speciesNameOf(t, ctx), ambient, descending);
                case BREED_NAME -> TextOrder.of(breedNameOf(t, ctx), ambient, descending);
                case BIRTH -> List.of(descending ? t.BIRTH.desc().nullsLast() : t.BIRTH.asc().nullsLast());
                case SIZE -> TextOrder.plain(sizeRankOf(t), descending);
                });
            }
        }
        fields.add(t.ID.asc());
        return fields;
    }

    /** The name of the customer of the pet in row {@code t}. */
    static Field<String> customerNameOf(EnPet t, QueryContext ctx) {
        var c = EN_CUSTOMER.as(ctx.alias("ocu"));
        return DSL.field(DSL.select(c.NAME)
                .from(c)
                .where(c.ID.eq(t.CUSTOMER_ID)));
    }

    /** The name of the species of the pet in row {@code t}, in the ambient's language. */
    static Field<String> speciesNameOf(EnPet t, QueryContext ctx) {
        var s = EN_SPECIES.as(ctx.alias("osp"));
        return DSL.field(DSL.select(SpeciesRepositoryImpl.nameOf(s)
                .read(ctx))
                .from(s)
                .where(s.ID.eq(t.SPECIES_ID)));
    }

    /** The name of the breed of the pet in row {@code t}, in the ambient's language; {@code null} for none. */
    static Field<String> breedNameOf(EnPet t, QueryContext ctx) {
        var b = EN_BREED.as(ctx.alias("obr"));
        return DSL.field(DSL.select(BreedRepositoryImpl.nameOf(b)
                .read(ctx))
                .from(b)
                .where(b.ID.eq(t.BREED_ID)));
    }

    /** The size of the pet in row {@code t} as its rank, from the smallest. */
    static Field<Integer> sizeRankOf(EnPet t) {
        var rank = DSL.choose(t.SIZE);
        var sizes = AnimalSize.values();
        org.jooq.CaseWhenStep<String, Integer> step = rank.when(DSL.inline(sizes[0].name()), DSL.inline(0));
        for (var i = 1; i < sizes.length; i++) {
            step = step.when(DSL.inline(sizes[i].name()), DSL.inline(i));
        }
        return step.otherwise(DSL.inline(sizes.length));
    }

    public static Condition applyConditions(JsonChildQueryBuilder<?, EnPet> cq) {
        if (cq.getCriteria() instanceof PetCriteria criteria) {
            return new ApplyConditions(cq.getChildTable(), cq.getCtx()).apply(criteria);
        }
        return DSL.noCondition();
    }

    public PetRepositoryImpl() {
        this(null);
    }

    private PetRepositoryImpl(PetshopAmbient ambient) {
        super(ambient);
    }

    @Override
    public PetRepository with(PetshopAmbient ambient) {
        return new PetRepositoryImpl(ambient);
    }

    @Override
    public int count(PetCriteria criteria) {
        return dsl().selectCount()
                .from(EN_PET)
                .where(new ApplyConditions(EN_PET, queryContext()).apply(criteria))
                .fetchOne()
                .value1();
    }

    @Override
    public List<Pet> fetch(PetCriteria criteria, int offset, int limit) {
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

    @Override
    public boolean insert(Pet pet) {
        var dsl = dsl();
        if (pet.id() == null) {
            pet.withId(dsl.nextval(SQ_PET));
        }
        var inserted = dsl.insertInto(EN_PET)
                .set(EN_PET.ID, pet.id())
                .set(EN_PET.CUSTOMER_ID, pet.customer() == null ? null : pet.customer()
                        .id())
                .set(EN_PET.NAME, pet.name())
                .set(EN_PET.SPECIES_ID, pet.species() == null ? null : pet.species()
                        .id())
                .set(EN_PET.BREED_ID, pet.breed() == null ? null : pet.breed()
                        .id())
                .set(EN_PET.SIZE, pet.size() == null ? null : pet.size()
                        .name())
                .set(EN_PET.SEX, pet.sex() == null ? null : pet.sex()
                        .name())
                .set(coatOf(EN_PET).write(pet.coat(), true, ambient()))
                .set(EN_PET.BIRTH, pet.birth())
                .set(EN_PET.NEUTERED, Boolean.TRUE.equals(pet.neutered()))
                .set(EN_PET.FATHER_ID, keyOf(pet.father()))
                .set(EN_PET.MOTHER_ID, keyOf(pet.mother()))
                .set(EN_PET.MAIN_PHOTO_ID, pet.mainPhoto() == null ? null : pet.mainPhoto()
                        .id())
                .set(allergiesOf(EN_PET).write(pet.allergies() == null ? "" : pet.allergies(), true, ambient()))
                .execute() > 0;
        if (inserted) {
            OWNED_WEIGHTS.insert(dsl, pet.id(), pet.weights(), PetRepositoryImpl::weightRow);
            OWNED_PHOTOS.insert(dsl, pet.id(), pet.photos(), PetRepositoryImpl::photoRow);
        }
        return inserted;
    }

    @Override
    public boolean update(Pet newBean, Pet oldBean, Pet projection) {
        if (newBean == null) {
            throw new InvalidRequestException("update of Pet without the new state");
        }
        var id = requireKey(newBean.id(), "update of Pet");
        if (projection == null) {
            projection = newProjection();
            if (oldBean == null) {
                oldBean = new Pet();
            }
        }
        var dsl = dsl();
        var step = dsl.update(EN_PET)
                .set(EN_PET.ID, id);
        var changes = false;
        if (Repository.changed(newBean, oldBean, projection, p -> keyOf(p.customer()))) {
            step.set(EN_PET.CUSTOMER_ID, keyOf(newBean.customer()));
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Pet::name)) {
            step.set(EN_PET.NAME, newBean.name());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, p -> p.species() == null ? null : p.species()
                .id())) {
            step.set(EN_PET.SPECIES_ID, newBean.species() == null ? null : newBean.species()
                    .id());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, p -> keyOf(p.breed() == null ? null : p.breed()
                .id()))) {
            step.set(EN_PET.BREED_ID, newBean.breed() == null ? null : newBean.breed()
                    .id());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Pet::size)) {
            step.set(EN_PET.SIZE, newBean.size() == null ? null : newBean.size()
                    .name());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Pet::sex)) {
            step.set(EN_PET.SEX, newBean.sex() == null ? null : newBean.sex()
                    .name());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Pet::coat)) {
            step.set(coatOf(EN_PET).write(newBean.coat(), false, ambient()));
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Pet::birth)) {
            step.set(EN_PET.BIRTH, newBean.birth());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Pet::neutered)) {
            step.set(EN_PET.NEUTERED, Boolean.TRUE.equals(newBean.neutered()));
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, p -> keyOf(p.father()))) {
            step.set(EN_PET.FATHER_ID, keyOf(newBean.father()));
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, p -> keyOf(p.mother()))) {
            step.set(EN_PET.MOTHER_ID, keyOf(newBean.mother()));
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, p -> p.mainPhoto() == null ? null : p.mainPhoto()
                .id())) {
            step.set(EN_PET.MAIN_PHOTO_ID, newBean.mainPhoto() == null ? null : newBean.mainPhoto()
                    .id());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Pet::allergies)) {
            step.set(allergiesOf(EN_PET).write(newBean.allergies() == null ? "" : newBean.allergies(), false,
                    ambient()));
            changes = true;
        }
        var updated = changes && step.where(EN_PET.ID.eq(id))
                .execute() > 0;
        // the weighings: rewritten when projected and changed
        if (projection.weights() != null && !sameWeights(newBean.weights(), oldBean.weights())) {
            OWNED_WEIGHTS.replace(dsl, id, newBean.weights(), PetRepositoryImpl::weightRow);
            updated = true;
        }
        if (projection.photos() != null && !Objects.equals(photoIdsOf(newBean), photoIdsOf(oldBean))) {
            OWNED_PHOTOS.replace(dsl, id, newBean.photos(), PetRepositoryImpl::photoRow);
            updated = true;
        }
        return updated;
    }

    /** Needs a criterion: none would take every pet. Takes the weighings along. */
    @Override
    public int delete(PetCriteria criteria) {
        requireFilter("Pet", criteria);
        var dsl = dsl();
        var where = new ApplyConditions(EN_PET, queryContext(dsl)).apply(criteria);
        var ids = DSL.select(EN_PET.ID)
                .from(EN_PET)
                .where(where);
        OWNED_WEIGHTS.deleteOf(dsl, ids);
        OWNED_PHOTOS.deleteOf(dsl, ids);
        return dsl.deleteFrom(EN_PET)
                .where(where)
                .execute();
    }

    private static Map<Field<?>, Object> weightRow(PetWeight weight, Integer position) {
        return Map.of(EN_PET_WEIGHT.WEIGHED_ON, weight.date(), EN_PET_WEIGHT.GRAMS, weight.grams());
    }

    private static boolean sameWeights(List<PetWeight> a, List<PetWeight> b) {
        if (a == null || b == null) {
            return a == b;
        }
        if (a.size() != b.size()) {
            return false;
        }
        for (var i = 0; i < a.size(); i++) {
            if (!Objects.equals(a.get(i)
                    .date(),
                    b.get(i)
                            .date())
                    || !Objects.equals(a.get(i)
                            .grams(),
                            b.get(i)
                                    .grams())) {
                return false;
            }
        }
        return true;
    }

    private static Long keyOf(Pet pet) {
        return pet == null ? null : pet.id();
    }

    private static Long keyOf(br.com.wdc.petshop.domain.customer.Customer customer) {
        return customer == null ? null : customer.id();
    }

    private static Long keyOf(Long key) {
        return key;
    }

    static final class ApplyConditions {

        private final EnPet t;

        private final QueryContext ctx;

        ApplyConditions(EnPet t, QueryContext ctx) {
            this.t = t;
            this.ctx = ctx;
        }

        Condition apply(PetCriteria criteria) {
            if (criteria == null) {
                return DSL.noCondition();
            }
            return CriterionTranslator.and(Arrays.asList(
                    CriterionTranslator.translate(this.t.ID, criteria.petId()),
                    CriterionTranslator.translate(this.t.CUSTOMER_ID, criteria.customerId()),
                    CriterionTranslator.translate(this.t.SPECIES_ID, criteria.speciesId()),
                    CriterionTranslator.translate(this.t.BREED_ID, criteria.breedId()),
                    CriterionTranslator.translate(this.t.NAME, criteria.name()),
                    CriterionTranslator.translate(this.t.SIZE, criteria.size(), AnimalSize::name),
                    CriterionTranslator.translate(this.t.FATHER_ID, criteria.fatherId()),
                    CriterionTranslator.translate(this.t.MOTHER_ID, criteria.motherId()),
                    search(criteria),
                    CriterionTranslator.anyOf(criteria.anyOf(), this::apply)));
        }

        /** Each word in the name, the customer's name, or the breed's or the species' name in the language. */
        private Condition search(PetCriteria criteria) {
            return FoldedWords.of(criteria.search(), word -> {
                var c = EN_CUSTOMER.as(this.ctx.alias("pcu"));
                var b = EN_BREED.as(this.ctx.alias("pbr"));
                var s = EN_SPECIES.as(this.ctx.alias("psp"));
                return List.of(
                        FoldedWords.containsFolded(this.t.NAME, word),
                        DSL.exists(DSL.selectOne()
                                .from(c)
                                .where(c.ID.eq(this.t.CUSTOMER_ID), FoldedWords.containsFolded(c.NAME, word))),
                        DSL.exists(DSL.selectOne()
                                .from(b)
                                .where(b.ID.eq(this.t.BREED_ID), FoldedWords.containsFolded(BreedRepositoryImpl.nameOf(b)
                                        .read(this.ctx), word))),
                        DSL.exists(DSL.selectOne()
                                .from(s)
                                .where(s.ID.eq(this.t.SPECIES_ID), FoldedWords.containsFolded(SpeciesRepositoryImpl
                                        .nameOf(s)
                                        .read(this.ctx), word))));
            });
        }
    }

    private static Long idOf(FileRecord entity) {
        return entity == null ? null : entity.id();
    }
}

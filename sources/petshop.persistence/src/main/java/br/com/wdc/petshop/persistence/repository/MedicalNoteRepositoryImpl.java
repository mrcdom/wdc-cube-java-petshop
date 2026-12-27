package br.com.wdc.petshop.persistence.repository;

import static br.com.wdc.petshop.persistence.scheme.Sequences.SQ_MEDICAL_NOTE;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_MEDICAL_NOTE;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_MEDICAL_NOTE_ATTACHMENT;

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
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.medicalnote.MedicalNote;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteAttachment;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteCriteria;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteRepository;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.persistence.scheme.tables.EnMedicalNote;
import br.com.wdc.petshop.persistence.scheme.tables.EnMedicalNoteAttachment;

/** The notes over jOOQ: the name translated; by key, or the most recent first. */
public class MedicalNoteRepositoryImpl extends AmbientRepositoryImpl implements MedicalNoteRepository {

    static TranslatedColumns htmlOf(EnMedicalNote t) {
        return new TranslatedColumns(t.HTML, t.HTML_PT, t.HTML_IT);
    }

    // @formatter:off
    /** A note's attachments, in order. */
    static final JsonQuery<MedicalNoteAttachment, EnMedicalNoteAttachment> ATTACHMENTS = new JsonQueryBuilder<MedicalNoteAttachment, EnMedicalNoteAttachment>()
            .setAlias("mna")
            .setBeanFactory(MedicalNoteAttachment::new)
            .setTableFactory(EN_MEDICAL_NOTE_ATTACHMENT::as)
            .setDSLContextSupplier(MedicalNoteRepositoryImpl::dsl)
            .setOrdering((t, criteria) -> List.of(t.POSITION.asc()))
            .addI32("position", a -> a.position(), (a, v) -> a.withPosition(v), t -> t.POSITION)
            .lazy(qb -> qb
                    .addBeanField("file", a -> a.file(), (a, v) -> a.withFile(v), FileRecordRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().FILE_ID))
                                    .and(FileRecordRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.FILE_ID)))
            .build();

    public static final JsonQuery<MedicalNote, EnMedicalNote> QUERY = new JsonQueryBuilder<MedicalNote, EnMedicalNote>()
            .setAlias("mn")
            .setBeanFactory(MedicalNote::new)
            .setTableFactory(EN_MEDICAL_NOTE::as)
            .setDSLContextSupplier(MedicalNoteRepositoryImpl::dsl)
            .setOrdering(MedicalNoteRepositoryImpl::orderingOf)
            .addI64("id",   v -> v.id(),   (v, x) -> v.withId(x),   t -> t.ID)
            .addLdt("date", v -> v.date(), (v, x) -> v.withDate(x), t -> t.WRITTEN_AT)
            .addStr("html", v -> v.html(), (v, x) -> v.withHtml(x), (t, ctx) -> htmlOf(t).read(ctx))
            .lazy(qb -> qb
                    .addBeanField("vet", v -> v.vet(), (v, x) -> v.withVet(x), UserRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().VET_ID))
                                    .and(UserRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.VET_ID))
                    .addBeanField("pet", v -> v.pet(), (v, x) -> v.withPet(x), PetRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().PET_ID))
                                    .and(PetRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.PET_ID))
                    .addBeanListField("attachments", v -> v.attachments(), (v, x) -> v.withAttachments(x), ATTACHMENTS,
                            cq -> cq.where()
                                    .and(cq.getChildTable().NOTE_ID.eq(cq.getSuperTable().ID))))
            .build();
    // @formatter:on

    private static final OwnedChildren<org.jooq.Record> OWNED_ATTACHMENTS = new OwnedChildren<>(
            EN_MEDICAL_NOTE_ATTACHMENT, EN_MEDICAL_NOTE_ATTACHMENT.NOTE_ID, EN_MEDICAL_NOTE_ATTACHMENT.POSITION);

    private static Map<Field<?>, Object> attachmentRow(MedicalNoteAttachment attachment, Integer position) {
        return Map.of(EN_MEDICAL_NOTE_ATTACHMENT.FILE_ID, attachment.file()
                .id());
    }

    private static List<Long> attachmentIdsOf(MedicalNote note) {
        return note.attachments() == null ? null : note.attachments()
                .stream()
                .map(a -> a.file() == null ? null : a.file()
                        .id())
                .toList();
    }

    public static List<SortField<?>> orderingOf(EnMedicalNote t, Object criteria) {
        if (criteria instanceof MedicalNoteCriteria noteCriteria
                && noteCriteria.orderBy() == MedicalNoteCriteria.OrderBy.MOST_RECENT_FIRST) {
            return List.of(t.WRITTEN_AT.desc(), t.ID.asc());
        }
        return List.of(t.ID.asc());
    }

    public static Condition applyConditions(JsonChildQueryBuilder<?, EnMedicalNote> cq) {
        if (cq.getCriteria() instanceof MedicalNoteCriteria criteria) {
            return new ApplyConditions(cq.getChildTable(), cq.getCtx()).apply(criteria);
        }
        return DSL.noCondition();
    }

    public MedicalNoteRepositoryImpl() {
        this(null);
    }

    private MedicalNoteRepositoryImpl(PetshopAmbient ambient) {
        super(ambient);
    }

    @Override
    public MedicalNoteRepository with(PetshopAmbient ambient) {
        return new MedicalNoteRepositoryImpl(ambient);
    }

    @Override
    public int count(MedicalNoteCriteria criteria) {
        return dsl().selectCount()
                .from(EN_MEDICAL_NOTE)
                .where(new ApplyConditions(EN_MEDICAL_NOTE, queryContext()).apply(criteria))
                .fetchOne()
                .value1();
    }

    @Override
    public List<MedicalNote> fetch(MedicalNoteCriteria criteria, int offset, int limit) {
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
    public boolean insert(MedicalNote note) {
        var dsl = dsl();
        if (note.id() == null) {
            note.withId(dsl.nextval(SQ_MEDICAL_NOTE));
        }
        var inserted = dsl.insertInto(EN_MEDICAL_NOTE)
                .set(EN_MEDICAL_NOTE.ID, note.id())
                .set(EN_MEDICAL_NOTE.PET_ID, petIdOf(note))
                .set(EN_MEDICAL_NOTE.WRITTEN_AT, note.date())
                .set(EN_MEDICAL_NOTE.VET_ID, note.vet() == null ? null : note.vet()
                        .id())
                .set(htmlOf(EN_MEDICAL_NOTE).write(note.html(), true, ambient()))
                .execute() > 0;
        if (inserted) {
            OWNED_ATTACHMENTS.insert(dsl, note.id(), note.attachments(), MedicalNoteRepositoryImpl::attachmentRow);
        }
        return inserted;
    }

    @Override
    public boolean update(MedicalNote newBean, MedicalNote oldBean, MedicalNote projection) {
        if (newBean == null) {
            throw new InvalidRequestException("update of MedicalNote without the new state");
        }
        var id = requireKey(newBean.id(), "update of MedicalNote");
        if (projection == null) {
            projection = newProjection();
            if (oldBean == null) {
                oldBean = new MedicalNote();
            }
        }
        var dsl = dsl();
        var step = dsl.update(EN_MEDICAL_NOTE)
                .set(EN_MEDICAL_NOTE.ID, id);
        var changes = false;
        if (Repository.changed(newBean, oldBean, projection, MedicalNoteRepositoryImpl::petIdOf)) {
            step.set(EN_MEDICAL_NOTE.PET_ID, petIdOf(newBean));
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, MedicalNote::date)) {
            step.set(EN_MEDICAL_NOTE.WRITTEN_AT, newBean.date());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, MedicalNoteRepositoryImpl::vetIdOf)) {
            step.set(EN_MEDICAL_NOTE.VET_ID, vetIdOf(newBean));
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, MedicalNote::html)) {
            step.set(htmlOf(EN_MEDICAL_NOTE).write(newBean.html(), false, ambient()));
            changes = true;
        }
        var updated = changes && step.where(EN_MEDICAL_NOTE.ID.eq(id))
                .execute() > 0;
        if (projection.attachments() != null && !Objects.equals(attachmentIdsOf(newBean), attachmentIdsOf(
                oldBean))) {
            OWNED_ATTACHMENTS.replace(dsl, id, newBean.attachments(), MedicalNoteRepositoryImpl::attachmentRow);
            updated = true;
        }
        return updated;
    }

    @Override
    public int delete(MedicalNoteCriteria criteria) {
        requireFilter("MedicalNote", criteria);
        var dsl = dsl();
        var where = new ApplyConditions(EN_MEDICAL_NOTE, queryContext(dsl)).apply(criteria);
        OWNED_ATTACHMENTS.deleteOf(dsl, DSL.select(EN_MEDICAL_NOTE.ID)
                .from(EN_MEDICAL_NOTE)
                .where(where));
        return dsl.deleteFrom(EN_MEDICAL_NOTE)
                .where(where)
                .execute();
    }

    private static Long vetIdOf(MedicalNote note) {
        return note.vet() == null ? null : note.vet()
                .id();
    }

    private static Long petIdOf(MedicalNote note) {
        Pet pet = note.pet();
        return pet == null ? null : pet.id();
    }

    static final class ApplyConditions {

        private final EnMedicalNote t;

        private final QueryContext ctx;

        ApplyConditions(EnMedicalNote t, QueryContext ctx) {
            this.t = t;
            this.ctx = ctx;
        }

        Condition apply(MedicalNoteCriteria criteria) {
            if (criteria == null) {
                return DSL.noCondition();
            }
            return CriterionTranslator.and(Arrays.asList(
                    CriterionTranslator.translate(this.t.ID, criteria.noteId()),
                    CriterionTranslator.translate(this.t.PET_ID, criteria.petId()),
                    CriterionTranslator.translate(this.t.VET_ID, criteria.vetId()),
                    CriterionTranslator.translate(this.t.WRITTEN_AT, criteria.date()),
                    CriterionTranslator.anyOf(criteria.anyOf(), this::apply)));
        }
    }
}

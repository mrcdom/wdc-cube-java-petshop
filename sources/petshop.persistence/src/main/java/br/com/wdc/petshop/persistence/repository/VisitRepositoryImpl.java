package br.com.wdc.petshop.persistence.repository;

import static br.com.wdc.petshop.persistence.scheme.Sequences.SQ_VISIT;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_PET;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_VISIT;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_VISIT_EVENT;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_VISIT_SERVICE;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.SortField;
import org.jooq.impl.DSL;
import org.jooq.impl.SQLDataType;

import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.framework.domain.repository.RowCap;
import br.com.wdc.framework.jooq.CriterionTranslator;
import br.com.wdc.framework.jooq.JsonChildQueryBuilder;
import br.com.wdc.framework.jooq.JsonQuery;
import br.com.wdc.framework.jooq.JsonQueryBuilder;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.visit.Visit;
import br.com.wdc.petshop.domain.visit.VisitCriteria;
import br.com.wdc.petshop.domain.visit.VisitDayCount;
import br.com.wdc.petshop.domain.visit.VisitEvent;
import br.com.wdc.petshop.domain.visit.VisitRepository;
import br.com.wdc.petshop.domain.visit.VisitService;
import br.com.wdc.petshop.domain.visit.VisitServiceLines;
import br.com.wdc.petshop.domain.visit.VisitStatus;
import br.com.wdc.petshop.domain.visit.VisitedBreed;
import br.com.wdc.petshop.persistence.scheme.tables.EnVisit;
import br.com.wdc.petshop.persistence.scheme.tables.EnVisitEvent;
import br.com.wdc.petshop.persistence.scheme.tables.EnVisitService;

/**
 * The visits over jOOQ: the notes translated; the services and the timeline owned child lists; by key, or by start
 * then professional; the reports' aggregates as one statement each.
 */
public class VisitRepositoryImpl extends AmbientRepositoryImpl implements VisitRepository {

    /** {@code serviceLines}' first line as one number: the visit's key times this, plus the position. */
    private static final long LINE_SPAN = 1_000_000L;

    static TranslatedColumns notesOf(EnVisit t) {
        return new TranslatedColumns(t.NOTES, t.NOTES_PT, t.NOTES_IT);
    }

    static TranslatedColumns eventNoteOf(EnVisitEvent t) {
        return new TranslatedColumns(t.NOTE, t.NOTE_PT, t.NOTE_IT);
    }

    // @formatter:off
    /** A visit's services, in order. */
    static final JsonQuery<VisitService, EnVisitService> SERVICES = new JsonQueryBuilder<VisitService, EnVisitService>()
            .setAlias("vs")
            .setBeanFactory(VisitService::new)
            .setTableFactory(EN_VISIT_SERVICE::as)
            .setDSLContextSupplier(VisitRepositoryImpl::dsl)
            .setOrdering((t, _) -> List.of(t.POSITION.asc()))
            .addI32("position", s -> s.position(), (s, v) -> s.withPosition(v), t -> t.POSITION)
            .lazy(qb -> qb
                    .addBeanField("service", s -> s.service(), (s, v) -> s.withService(v), ServiceRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().SERVICE_ID))
                                    .and(ServiceRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.SERVICE_ID)))
            .build();

    /** A visit's timeline, in order. */
    static final JsonQuery<VisitEvent, EnVisitEvent> EVENTS = new JsonQueryBuilder<VisitEvent, EnVisitEvent>()
            .setAlias("ve")
            .setBeanFactory(VisitEvent::new)
            .setTableFactory(EN_VISIT_EVENT::as)
            .setDSLContextSupplier(VisitRepositoryImpl::dsl)
            .setOrdering((t, _) -> List.of(t.POSITION.asc()))
            .addI32("position", e -> e.position(), (e, v) -> e.withPosition(v), t -> t.POSITION)
            .addLdt("at",       e -> e.at(),       (e, v) -> e.withAt(v),       t -> t.HAPPENED_AT)
            .addEnm("status",   e -> e.status(),   (e, v) -> e.withStatus(v),   VisitStatus.class, VisitStatus::valueOf, t -> t.STATUS)
            .addStr("note",     e -> e.note(),     (e, v) -> e.withNote(v),     (t, ctx) -> eventNoteOf(t).read(ctx))
            .lazy(qb -> qb
                    .addBeanField("user", e -> e.user(), (e, v) -> e.withUser(v), UserRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().USER_ID))
                                    .and(UserRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.USER_ID)))
            .build();

    public static final JsonQuery<Visit, EnVisit> QUERY = new JsonQueryBuilder<Visit, EnVisit>()
            .setAlias("vi")
            .setBeanFactory(Visit::new)
            .setTableFactory(EN_VISIT::as)
            .setDSLContextSupplier(VisitRepositoryImpl::dsl)
            .setOrdering(VisitRepositoryImpl::orderingOf)
            .addI64("id",     v -> v.id(),     (v, x) -> v.withId(x),     t -> t.ID)
            .addLdt("start",  v -> v.start(),  (v, x) -> v.withStart(x),  t -> t.STARTS_AT)
            .addLdt("end",    v -> v.end(),    (v, x) -> v.withEnd(x),    t -> t.ENDS_AT)
            .addEnm("status", v -> v.status(), (v, x) -> v.withStatus(x), VisitStatus.class, VisitStatus::valueOf, t -> t.STATUS)
            .addStr("notes",  v -> v.notes(),  (v, x) -> v.withNotes(x),  (t, ctx) -> notesOf(t).read(ctx))
            .lazy(qb -> qb
                    .addBeanField("unit", v -> v.unit(), (v, x) -> v.withUnit(x), UnitRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().UNIT_ID))
                                    .and(UnitRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.UNIT_ID))
                    .addBeanField("pet", v -> v.pet(), (v, x) -> v.withPet(x), PetRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().PET_ID))
                                    .and(PetRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.PET_ID))
                    .addBeanField("professional", v -> v.professional(), (v, x) -> v.withProfessional(x), UserRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().PROFESSIONAL_ID))
                                    .and(UserRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.PROFESSIONAL_ID))
                    .addBeanListField("services", v -> v.services(), (v, x) -> v.withServices(x), SERVICES,
                            cq -> cq.where()
                                    .and(cq.getChildTable().VISIT_ID.eq(cq.getSuperTable().ID)))
                    .addBeanListField("events", v -> v.events(), (v, x) -> v.withEvents(x), EVENTS,
                            cq -> cq.where()
                                    .and(cq.getChildTable().VISIT_ID.eq(cq.getSuperTable().ID))))
            .build();
    // @formatter:on

    private static final OwnedChildren<org.jooq.Record> OWNED_SERVICES = new OwnedChildren<>(EN_VISIT_SERVICE,
            EN_VISIT_SERVICE.VISIT_ID, EN_VISIT_SERVICE.POSITION);

    private static final OwnedChildren<org.jooq.Record> OWNED_EVENTS = new OwnedChildren<>(EN_VISIT_EVENT,
            EN_VISIT_EVENT.VISIT_ID, EN_VISIT_EVENT.POSITION);

    /** By key; {@code BY_START}: by start, then by professional. */
    public static List<SortField<?>> orderingOf(EnVisit t, Object criteria) {
        if (criteria instanceof VisitCriteria visitCriteria && visitCriteria.orderBy() == VisitCriteria.OrderBy.BY_START) {
            return List.of(t.STARTS_AT.asc(), t.PROFESSIONAL_ID.asc(), t.ID.asc());
        }
        return List.of(t.ID.asc());
    }

    public static Condition applyConditions(JsonChildQueryBuilder<?, EnVisit> cq) {
        if (cq.getCriteria() instanceof VisitCriteria criteria) {
            return new ApplyConditions(cq.getChildTable()).apply(criteria);
        }
        return DSL.noCondition();
    }

    public VisitRepositoryImpl() {
        this(null);
    }

    private VisitRepositoryImpl(PetshopAmbient ambient) {
        super(ambient);
    }

    @Override
    public VisitRepository with(PetshopAmbient ambient) {
        return new VisitRepositoryImpl(ambient);
    }

    @Override
    public int count(VisitCriteria criteria) {
        return dsl().selectCount()
                .from(EN_VISIT)
                .where(new ApplyConditions(EN_VISIT).apply(criteria))
                .fetchOne()
                .value1();
    }

    @Override
    public List<Visit> fetch(VisitCriteria criteria, int offset, int limit) {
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
    public boolean insert(Visit visit) {
        var dsl = dsl();
        if (visit.id() == null) {
            visit.withId(dsl.nextval(SQ_VISIT));
        }
        var inserted = dsl.insertInto(EN_VISIT)
                .set(EN_VISIT.ID, visit.id())
                .set(EN_VISIT.UNIT_ID, visit.unit() == null ? null : visit.unit()
                        .id())
                .set(EN_VISIT.PET_ID, visit.pet() == null ? null : visit.pet()
                        .id())
                .set(EN_VISIT.PROFESSIONAL_ID, visit.professional() == null ? null : visit.professional()
                        .id())
                .set(EN_VISIT.STARTS_AT, visit.start())
                .set(EN_VISIT.ENDS_AT, visit.end())
                .set(EN_VISIT.STATUS, visit.status() == null ? null : visit.status()
                        .name())
                .set(notesOf(EN_VISIT).write(visit.notes() == null ? "" : visit.notes(), true, ambient()))
                .execute() > 0;
        if (inserted) {
            OWNED_SERVICES.insert(dsl, visit.id(), visit.services(), VisitRepositoryImpl::serviceRow);
            if (visit.events() != null) {
                for (var i = 0; i < visit.events()
                        .size(); i++) {
                    insertEvent(dsl, visit.id(), i + 1, visit.events()
                            .get(i));
                }
            }
        }
        return inserted;
    }

    @Override
    public boolean update(Visit newBean, Visit oldBean, Visit projection) {
        if (newBean == null) {
            throw new InvalidRequestException("update of Visit without the new state");
        }
        var id = requireKey(newBean.id(), "update of Visit");
        if (projection == null) {
            projection = newProjection();
            if (oldBean == null) {
                oldBean = new Visit();
            }
        }
        var dsl = dsl();
        var step = dsl.update(EN_VISIT)
                .set(EN_VISIT.ID, id);
        var changes = false;
        if (Repository.changed(newBean, oldBean, projection, v -> v.unit() == null ? null : v.unit()
                .id())) {
            step.set(EN_VISIT.UNIT_ID, newBean.unit() == null ? null : newBean.unit()
                    .id());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, v -> v.pet() == null ? null : v.pet()
                .id())) {
            step.set(EN_VISIT.PET_ID, newBean.pet() == null ? null : newBean.pet()
                    .id());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, v -> v.professional() == null ? null : v.professional()
                .id())) {
            step.set(EN_VISIT.PROFESSIONAL_ID, newBean.professional() == null ? null : newBean.professional()
                    .id());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Visit::start)) {
            step.set(EN_VISIT.STARTS_AT, newBean.start());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Visit::end)) {
            step.set(EN_VISIT.ENDS_AT, newBean.end());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Visit::status)) {
            step.set(EN_VISIT.STATUS, newBean.status() == null ? null : newBean.status()
                    .name());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Visit::notes)) {
            step.set(notesOf(EN_VISIT).write(newBean.notes() == null ? "" : newBean.notes(), false, ambient()));
            changes = true;
        }
        var updated = changes && step.where(EN_VISIT.ID.eq(id))
                .execute() > 0;
        // the services: rewritten when projected and changed
        if (projection.services() != null && !Objects.equals(serviceIdsOf(newBean), serviceIdsOf(oldBean))) {
            OWNED_SERVICES.replace(dsl, id, newBean.services(), VisitRepositoryImpl::serviceRow);
            updated = true;
        }
        // the timeline: compared by position
        if (projection.events() != null && writeEvents(dsl, id, newBean.events(), oldBean.events())) {
            updated = true;
        }
        return updated;
    }

    /** Needs a criterion: none would take every visit. Takes the services and the timeline along. */
    @Override
    public int delete(VisitCriteria criteria) {
        requireFilter("Visit", criteria);
        var dsl = dsl();
        var where = new ApplyConditions(EN_VISIT).apply(criteria);
        var ids = DSL.select(EN_VISIT.ID)
                .from(EN_VISIT)
                .where(where);
        OWNED_SERVICES.deleteOf(dsl, ids);
        OWNED_EVENTS.deleteOf(dsl, ids);
        return dsl.deleteFrom(EN_VISIT)
                .where(where)
                .execute();
    }

    // :: The timeline

    private void insertEvent(DSLContext dsl, long visitId, int position, VisitEvent event) {
        var step = dsl.insertInto(EN_VISIT_EVENT)
                .set(EN_VISIT_EVENT.VISIT_ID, visitId)
                .set(EN_VISIT_EVENT.POSITION, position)
                .set(eventColumns(event));
        var texts = event.noteTexts();
        if (texts != null) {
            step.set(EN_VISIT_EVENT.NOTE, texts.en())
                    .set(EN_VISIT_EVENT.NOTE_PT, texts.pt())
                    .set(EN_VISIT_EVENT.NOTE_IT, texts.it())
                    .execute();
        } else {
            step.set(eventNoteOf(EN_VISIT_EVENT).write(event.note() == null ? "" : event.note(), true, ambient()))
                    .execute();
        }
    }

    private static Map<Field<?>, Object> eventColumns(VisitEvent event) {
        var columns = new LinkedHashMap<Field<?>, Object>();
        columns.put(EN_VISIT_EVENT.HAPPENED_AT, event.at());
        columns.put(EN_VISIT_EVENT.STATUS, event.status() == null ? null : event.status()
                .name());
        columns.put(EN_VISIT_EVENT.USER_ID, event.user() == null ? null : event.user()
                .id());
        return columns;
    }

    /**
     * Writes the timeline by position: a changed event is updated (its note in the ambient's language, when it changed),
     * a new one inserted, a missing one deleted. Answers whether anything was written.
     */
    private boolean writeEvents(DSLContext dsl, long visitId, List<VisitEvent> events, List<VisitEvent> before) {
        var now = events == null ? List.<VisitEvent>of() : events;
        var was = before == null ? List.<VisitEvent>of() : before;
        var written = false;
        for (var i = 0; i < now.size(); i++) {
            written |= writeEvent(dsl, visitId, i + 1, now.get(i), i < was.size() ? was.get(i) : null);
        }
        if (was.size() > now.size()) {
            dsl.deleteFrom(EN_VISIT_EVENT)
                    .where(EN_VISIT_EVENT.VISIT_ID.eq(visitId), EN_VISIT_EVENT.POSITION.gt(now.size()))
                    .execute();
            written = true;
        }
        return written;
    }

    private static List<Object> eventValue(VisitEvent event) {
        return Arrays.asList(event.at(), event.status(), event.user() == null ? null : event.user()
                .id(), event.note());
    }

    private static Map<Field<?>, Object> serviceRow(VisitService service, Integer position) {
        return Map.of(EN_VISIT_SERVICE.SERVICE_ID, service.service()
                .id());
    }

    private static List<Long> serviceIdsOf(Visit visit) {
        return visit.services() == null ? null : visit.services()
                .stream()
                .map(s -> idOf(s.service()))
                .toList();
    }

    // :: The reports' aggregates

    @Override
    public List<VisitDayCount> countsByDay(VisitCriteria criteria) {
        var dsl = dsl();
        var t = EN_VISIT.as("v");
        var first = EN_VISIT_SERVICE.as("first_vs");
        var day = DSL.cast(t.STARTS_AT, SQLDataType.LOCALDATE)
                .as("day");
        var firstService = DSL.field(DSL.select(first.SERVICE_ID)
                .from(first)
                .where(first.VISIT_ID.eq(t.ID))
                .orderBy(first.POSITION)
                .limit(1))
                .as("first_service_id");
        var rows = dsl.select(day, firstService, DSL.count()
                .as("count"))
                .from(t)
                .where(new ApplyConditions(t).apply(criteria))
                .groupBy(DSL.inline(1), DSL.inline(2))
                .orderBy(DSL.inline(1)
                        .asc(),
                        DSL.inline(2)
                                .asc()
                                .nullsLast())
                .fetch();
        var out = new ArrayList<VisitDayCount>(rows.size());
        for (var row : rows) {
            out.add(new VisitDayCount(row.value1(), row.value2(), row.value3()));
        }
        return out;
    }

    @Override
    public List<VisitServiceLines> serviceLines(VisitCriteria criteria) {
        var dsl = dsl();
        var s = EN_VISIT_SERVICE.as("line_service");
        var v = EN_VISIT.as("line_visit");
        var p = EN_PET.as("line_pet");
        var firstLine = DSL.min(v.ID.mul(LINE_SPAN)
                .plus(s.POSITION))
                .as("first_line");
        var rows = dsl.select(v.UNIT_ID, s.SERVICE_ID, p.SIZE, DSL.count()
                .as("lines"), firstLine)
                .from(s)
                .join(v)
                .on(s.VISIT_ID.eq(v.ID))
                .join(p)
                .on(p.ID.eq(v.PET_ID))
                .where(s.SERVICE_ID.isNotNull(), new ApplyConditions(v).apply(criteria))
                .groupBy(v.UNIT_ID, s.SERVICE_ID, p.SIZE)
                .orderBy(v.UNIT_ID.asc(), firstLine.asc())
                .fetch();
        var out = new ArrayList<VisitServiceLines>(rows.size());
        for (var row : rows) {
            long first = row.value5();
            out.add(new VisitServiceLines(row.value1(), row.value2(), AnimalSize.valueOf(row.value3()), row.value4(),
                    first / LINE_SPAN, (int) (first % LINE_SPAN)));
        }
        return out;
    }

    @Override
    public List<VisitedBreed> visitedPetsByBreed(VisitCriteria criteria) {
        var dsl = dsl();
        var t = EN_VISIT.as("v");
        var p = EN_PET.as("p");
        var rows = dsl.select(p.BREED_ID, DSL.countDistinct(p.ID)
                .as("pets"))
                .from(t)
                .join(p)
                .on(p.ID.eq(t.PET_ID))
                .where(p.BREED_ID.isNotNull(), new ApplyConditions(t).apply(criteria))
                .groupBy(p.BREED_ID)
                .orderBy(p.BREED_ID.asc())
                .fetch();
        var out = new ArrayList<VisitedBreed>(rows.size());
        for (var row : rows) {
            out.add(new VisitedBreed(row.value1(), row.value2()));
        }
        return out;
    }

    static final class ApplyConditions {

        private final EnVisit t;

        ApplyConditions(EnVisit t) {
            this.t = t;
        }

        Condition apply(VisitCriteria criteria) {
            if (criteria == null) {
                return DSL.noCondition();
            }
            return CriterionTranslator.and(Arrays.asList(
                    CriterionTranslator.translate(this.t.ID, criteria.visitId()),
                    CriterionTranslator.translate(this.t.UNIT_ID, criteria.unitId()),
                    CriterionTranslator.translate(this.t.PET_ID, criteria.petId()),
                    CriterionTranslator.translate(this.t.PROFESSIONAL_ID, criteria.professionalId()),
                    CriterionTranslator.translate(this.t.STATUS, criteria.status(), VisitStatus::name),
                    CriterionTranslator.translate(this.t.STARTS_AT, criteria.start()),
                    CriterionTranslator.anyOf(criteria.anyOf(), this::apply)));
        }
    }

    private static Long idOf(Service entity) {
        return entity == null ? null : entity.id();
    }

    /** Writes the event at {@code position} over the one it was ({@code null}: a new one); answers whether it wrote. */
    private boolean writeEvent(DSLContext dsl, long visitId, int position, VisitEvent event, VisitEvent old) {
        if (old == null) {
            insertEvent(dsl, visitId, position, event);
            return true;
        }
        if (Objects.equals(eventValue(event), eventValue(old))) {
            return false;
        }
        var step = dsl.update(EN_VISIT_EVENT)
                .set(eventColumns(event));
        if (!Objects.equals(event.note(), old.note())) {
            step.set(eventNoteOf(EN_VISIT_EVENT).write(event.note() == null ? "" : event.note(), false, ambient()));
        }
        step.where(EN_VISIT_EVENT.VISIT_ID.eq(visitId), EN_VISIT_EVENT.POSITION.eq(position))
                .execute();
        return true;
    }
}

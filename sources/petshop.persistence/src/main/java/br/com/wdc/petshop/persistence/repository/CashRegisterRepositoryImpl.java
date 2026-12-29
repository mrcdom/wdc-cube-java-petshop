package br.com.wdc.petshop.persistence.repository;

import static br.com.wdc.petshop.persistence.scheme.Sequences.SQ_CASH_REGISTER;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_CASH_MOVEMENT;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_CASH_REGISTER;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_SALE;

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

import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.framework.domain.repository.RowCap;
import br.com.wdc.framework.jooq.CriterionTranslator;
import br.com.wdc.framework.jooq.JsonChildQueryBuilder;
import br.com.wdc.framework.jooq.JsonQuery;
import br.com.wdc.framework.jooq.JsonQueryBuilder;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.cashregister.CashMovement;
import br.com.wdc.petshop.domain.cashregister.CashMovementKind;
import br.com.wdc.petshop.domain.cashregister.CashRegister;
import br.com.wdc.petshop.domain.cashregister.CashRegisterCriteria;
import br.com.wdc.petshop.domain.cashregister.CashRegisterRepository;
import br.com.wdc.petshop.persistence.scheme.tables.EnCashMovement;
import br.com.wdc.petshop.persistence.scheme.tables.EnCashRegister;

/**
 * The cash registers over jOOQ: the movements an owned child list compared by position, their note translated; the
 * register's sales; by key, or the most recent day first.
 */
public class CashRegisterRepositoryImpl extends AmbientRepositoryImpl implements CashRegisterRepository {

    static TranslatedColumns noteOf(EnCashMovement t) {
        return new TranslatedColumns(t.NOTE, t.NOTE_PT, t.NOTE_IT);
    }

    // @formatter:off
    /** A register's movements, in order. */
    static final JsonQuery<CashMovement, EnCashMovement> MOVEMENTS = new JsonQueryBuilder<CashMovement, EnCashMovement>()
            .setAlias("cmv")
            .setBeanFactory(CashMovement::new)
            .setTableFactory(EN_CASH_MOVEMENT::as)
            .setDSLContextSupplier(CashRegisterRepositoryImpl::dsl)
            .setOrdering((t, _) -> List.of(t.POSITION.asc()))
            .addI32("position", m -> m.position(), (m, v) -> m.withPosition(v), t -> t.POSITION)
            .addEnm("kind",     m -> m.kind(),     (m, v) -> m.withKind(v),     CashMovementKind.class, CashMovementKind::valueOf, t -> t.KIND)
            .addI32("amount",   m -> m.amount(),   (m, v) -> m.withAmount(v),   t -> t.AMOUNT)
            .addLdt("at",       m -> m.at(),       (m, v) -> m.withAt(v),       t -> t.HAPPENED_AT)
            .addStr("note",     m -> m.note(),     (m, v) -> m.withNote(v),     (t, ctx) -> noteOf(t).read(ctx))
            .build();

    public static final JsonQuery<CashRegister, EnCashRegister> QUERY = new JsonQueryBuilder<CashRegister, EnCashRegister>()
            .setAlias("cr")
            .setBeanFactory(CashRegister::new)
            .setTableFactory(EN_CASH_REGISTER::as)
            .setDSLContextSupplier(CashRegisterRepositoryImpl::dsl)
            .setOrdering(CashRegisterRepositoryImpl::orderingOf)
            .addI64("id",         c -> c.id(),         (c, v) -> c.withId(v),         t -> t.ID)
            .addDay("date",       c -> c.date(),       (c, v) -> c.withDate(v),       t -> t.DAY)
            .addI32("opening",    c -> c.opening(),    (c, v) -> c.withOpening(v),    t -> t.OPENING)
            .addI32("closing",    c -> c.closing(),    (c, v) -> c.withClosing(v),    t -> t.CLOSING)
            .addI32("difference", c -> c.difference(), (c, v) -> c.withDifference(v), t -> t.DIFFERENCE)
            .lazy(qb -> qb
                    .addBeanField("unit", c -> c.unit(), (c, v) -> c.withUnit(v), UnitRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().UNIT_ID))
                                    .and(UnitRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.UNIT_ID))
                    .addBeanListField("movements", c -> c.movements(), (c, v) -> c.withMovements(v), MOVEMENTS,
                            cq -> cq.where()
                                    .and(cq.getChildTable().CASH_REGISTER_ID.eq(cq.getSuperTable().ID)))
                    .addBeanListField("sales", c -> c.sales(), (c, v) -> c.withSales(v), SaleRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().CASH_ID.eq(cq.getSuperTable().ID))
                                    .and(SaleRepositoryImpl.applyConditions(cq))))
            .build();
    // @formatter:on

    /** By key; {@code MOST_RECENT_FIRST}: by day, descending, then by key. */
    public static List<SortField<?>> orderingOf(EnCashRegister t, Object criteria) {
        if (criteria instanceof CashRegisterCriteria cashCriteria
                && cashCriteria.orderBy() == CashRegisterCriteria.OrderBy.MOST_RECENT_FIRST) {
            return List.of(t.DAY.desc(), t.ID.asc());
        }
        return List.of(t.ID.asc());
    }

    public static Condition applyConditions(JsonChildQueryBuilder<?, EnCashRegister> cq) {
        if (cq.getCriteria() instanceof CashRegisterCriteria criteria) {
            return new ApplyConditions(cq.getChildTable()).apply(criteria);
        }
        return DSL.noCondition();
    }

    public CashRegisterRepositoryImpl() {
        this(null);
    }

    private CashRegisterRepositoryImpl(PetshopAmbient ambient) {
        super(ambient);
    }

    @Override
    public CashRegisterRepository with(PetshopAmbient ambient) {
        return new CashRegisterRepositoryImpl(ambient);
    }

    @Override
    public int count(CashRegisterCriteria criteria) {
        return dsl().selectCount()
                .from(EN_CASH_REGISTER)
                .where(new ApplyConditions(EN_CASH_REGISTER).apply(criteria))
                .fetchOne()
                .value1();
    }

    @Override
    public List<CashRegister> fetch(CashRegisterCriteria criteria, int offset, int limit) {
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
    public boolean insert(CashRegister register) {
        var dsl = dsl();
        if (register.id() == null) {
            register.withId(dsl.nextval(SQ_CASH_REGISTER));
        }
        var inserted = dsl.insertInto(EN_CASH_REGISTER)
                .set(EN_CASH_REGISTER.ID, register.id())
                .set(EN_CASH_REGISTER.UNIT_ID, register.unit() == null ? null : register.unit()
                        .id())
                .set(EN_CASH_REGISTER.DAY, register.date())
                .set(EN_CASH_REGISTER.OPENING, register.opening())
                .set(EN_CASH_REGISTER.CLOSING, register.closing())
                .set(EN_CASH_REGISTER.DIFFERENCE, register.difference())
                .execute() > 0;
        if (inserted && register.movements() != null) {
            for (var i = 0; i < register.movements()
                    .size(); i++) {
                insertMovement(dsl, register.id(), i + 1, register.movements()
                        .get(i));
            }
        }
        return inserted;
    }

    @Override
    public boolean update(CashRegister newBean, CashRegister oldBean, CashRegister projection) {
        if (newBean == null) {
            throw new InvalidRequestException("update of CashRegister without the new state");
        }
        var id = requireKey(newBean.id(), "update of CashRegister");
        if (projection == null) {
            projection = newProjection();
            if (oldBean == null) {
                oldBean = new CashRegister();
            }
        }
        var dsl = dsl();
        var step = dsl.update(EN_CASH_REGISTER)
                .set(EN_CASH_REGISTER.ID, id);
        var changes = false;
        if (Repository.changed(newBean, oldBean, projection, c -> c.unit() == null ? null : c.unit()
                .id())) {
            step.set(EN_CASH_REGISTER.UNIT_ID, newBean.unit() == null ? null : newBean.unit()
                    .id());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, CashRegister::date)) {
            step.set(EN_CASH_REGISTER.DAY, newBean.date());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, CashRegister::opening)) {
            step.set(EN_CASH_REGISTER.OPENING, newBean.opening());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, CashRegister::closing)) {
            step.set(EN_CASH_REGISTER.CLOSING, newBean.closing());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, CashRegister::difference)) {
            step.set(EN_CASH_REGISTER.DIFFERENCE, newBean.difference());
            changes = true;
        }
        var updated = changes && step.where(EN_CASH_REGISTER.ID.eq(id))
                .execute() > 0;
        if (projection.movements() != null && writeMovements(dsl, id, newBean.movements(), oldBean.movements())) {
            updated = true;
        }
        return updated;
    }

    /** Needs a criterion; keeps a register with sales. Takes the movements along. */
    @Override
    public int delete(CashRegisterCriteria criteria) {
        requireFilter("CashRegister", criteria);
        var dsl = dsl();
        var where = new ApplyConditions(EN_CASH_REGISTER).apply(criteria);
        var s = EN_SALE.as("register_sale");
        if (dsl.fetchExists(DSL.selectOne()
                .from(EN_CASH_REGISTER)
                .where(where, DSL.exists(DSL.selectOne()
                        .from(s)
                        .where(s.CASH_ID.eq(EN_CASH_REGISTER.ID)))))) {
            throw new InvalidRequestException("delete of CashRegister with sales");
        }
        dsl.deleteFrom(EN_CASH_MOVEMENT)
                .where(EN_CASH_MOVEMENT.CASH_REGISTER_ID.in(DSL.select(EN_CASH_REGISTER.ID)
                        .from(EN_CASH_REGISTER)
                        .where(where)))
                .execute();
        return dsl.deleteFrom(EN_CASH_REGISTER)
                .where(where)
                .execute();
    }

    // :: The movements

    private void insertMovement(DSLContext dsl, long registerId, int position, CashMovement movement) {
        var step = dsl.insertInto(EN_CASH_MOVEMENT)
                .set(EN_CASH_MOVEMENT.CASH_REGISTER_ID, registerId)
                .set(EN_CASH_MOVEMENT.POSITION, position)
                .set(movementColumns(movement));
        var texts = movement.noteTexts();
        if (texts != null) {
            step.set(EN_CASH_MOVEMENT.NOTE, texts.en())
                    .set(EN_CASH_MOVEMENT.NOTE_PT, texts.pt())
                    .set(EN_CASH_MOVEMENT.NOTE_IT, texts.it())
                    .execute();
        } else {
            step.set(noteOf(EN_CASH_MOVEMENT).write(movement.note() == null ? "" : movement.note(), true, ambient()))
                    .execute();
        }
    }

    private static Map<Field<?>, Object> movementColumns(CashMovement movement) {
        var columns = new LinkedHashMap<Field<?>, Object>();
        columns.put(EN_CASH_MOVEMENT.KIND, movement.kind() == null ? null : movement.kind()
                .name());
        columns.put(EN_CASH_MOVEMENT.AMOUNT, movement.amount());
        columns.put(EN_CASH_MOVEMENT.HAPPENED_AT, movement.at());
        return columns;
    }

    /**
     * Writes the movements by position: a changed one is updated (its note in the ambient's language, when it
     * changed), a new one inserted, a missing one deleted. Answers whether anything was written.
     */
    private boolean writeMovements(DSLContext dsl, long registerId, List<CashMovement> movements,
            List<CashMovement> before) {
        var now = movements == null ? List.<CashMovement>of() : movements;
        var was = before == null ? List.<CashMovement>of() : before;
        var written = false;
        for (var i = 0; i < now.size(); i++) {
            written |= writeMovement(dsl, registerId, i + 1, now.get(i), i < was.size() ? was.get(i) : null);
        }
        if (was.size() > now.size()) {
            dsl.deleteFrom(EN_CASH_MOVEMENT)
                    .where(EN_CASH_MOVEMENT.CASH_REGISTER_ID.eq(registerId), EN_CASH_MOVEMENT.POSITION.gt(now.size()))
                    .execute();
            written = true;
        }
        return written;
    }

    private static List<Object> valueOf(CashMovement movement) {
        return Arrays.asList(movement.kind(), movement.amount(), movement.at(), movement.note());
    }

    static final class ApplyConditions {

        private final EnCashRegister t;

        ApplyConditions(EnCashRegister t) {
            this.t = t;
        }

        Condition apply(CashRegisterCriteria criteria) {
            if (criteria == null) {
                return DSL.noCondition();
            }
            return CriterionTranslator.and(Arrays.asList(
                    CriterionTranslator.translate(this.t.ID, criteria.cashId()),
                    CriterionTranslator.translate(this.t.UNIT_ID, criteria.unitId()),
                    CriterionTranslator.translate(this.t.DAY, criteria.date()),
                    criteria.hasOpen() ? CriterionTranslator.translate(DSL.field(this.t.CLOSING.isNull()), criteria
                            .open()) : DSL.noCondition(),
                    CriterionTranslator.anyOf(criteria.anyOf(), this::apply)));
        }
    }

    /** Writes the movement at {@code position} over the one it was ({@code null}: a new one); answers whether it wrote. */
    private boolean writeMovement(DSLContext dsl, long registerId, int position, CashMovement movement, CashMovement old) {
        if (old == null) {
            insertMovement(dsl, registerId, position, movement);
            return true;
        }
        if (Objects.equals(valueOf(movement), valueOf(old))) {
            return false;
        }
        var step = dsl.update(EN_CASH_MOVEMENT)
                .set(movementColumns(movement));
        if (!Objects.equals(movement.note(), old.note())) {
            step.set(noteOf(EN_CASH_MOVEMENT).write(movement.note() == null ? "" : movement.note(), false, ambient()));
        }
        step.where(EN_CASH_MOVEMENT.CASH_REGISTER_ID.eq(registerId), EN_CASH_MOVEMENT.POSITION.eq(position))
                .execute();
        return true;
    }
}

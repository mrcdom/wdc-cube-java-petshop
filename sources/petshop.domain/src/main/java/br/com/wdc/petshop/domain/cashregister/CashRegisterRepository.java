package br.com.wdc.petshop.domain.cashregister;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.petshop.domain.AmbientRepository;
import br.com.wdc.petshop.domain.unit.Unit;

/**
 * The cash registers. The movements are owned, their note translated: an insert writes them; an update compares them
 * by position when projected and changed (a new one writes the note to the default column too; a changed one only to
 * the language's). By key; {@code MOST_RECENT_FIRST}: by day, descending. A delete needs a criterion, and keeps a
 * register with sales; the movements go along.
 */
public interface CashRegisterRepository
        extends Repository<CashRegister, CashRegisterCriteria, Long>, AmbientRepository<CashRegisterRepository> {

    AtomicReference<CashRegisterRepository> BEAN = new AtomicReference<>();

    @Override
    default CashRegister newProjection() {
        var pv = ProjectionValues.INSTANCE;
        return new CashRegister()
                .withId(pv.i64)
                .withUnit(new Unit().withId(pv.i64))
                .withDate(LocalDate.MIN)
                .withOpening(pv.i32)
                .withClosing(pv.i32)
                .withDifference(pv.i32);
    }

    @Override
    default CashRegister fetchById(Long cashId, CashRegister projection) {
        if (cashId == null) {
            return null;
        }
        var found = fetch(new CashRegisterCriteria()
                .withCashId(cashId)
                .withProjection(projection != null ? projection : newProjection()), 0, 1);
        return found.isEmpty() ? null : found.get(0);
    }
}

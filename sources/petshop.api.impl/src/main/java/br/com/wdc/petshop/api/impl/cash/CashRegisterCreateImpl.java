package br.com.wdc.petshop.api.impl.cash;

import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.cash.CashRegisterCreate;
import br.com.wdc.petshop.api.cash.CashStructs;
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.domain.cashregister.CashRegister;
import br.com.wdc.petshop.domain.cashregister.CashRegisterCriteria;
import br.com.wdc.petshop.domain.cashregister.CashRegisterRepository;
import br.com.wdc.petshop.domain.unit.Unit;

/** Opens today's register of one of the caller's units: one a day. */
public final class CashRegisterCreateImpl implements ApiImpl<CashRegisterCreate, CashSummary> {

    /** The largest amount a register takes, in cents. */
    static final int MAX_AMOUNT = 10_000_000;

    @Override
    public CashSummary run(CashRegisterCreate action, ApiContext context) {
        context.requireRole(CashRegisterCreate.ROLES);
        var fields = action.register();
        var unitId = fields == null ? null : fields.unitId();
        if (unitId == null || !UserUnits.of(context)
                .contains(unitId)) {
            throw new ApiException(CashStructs.Error.UNIT_NOT_YOURS);
        }
        var registers = CashRegisterRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var today = context.today();
        if (registers.count(new CashRegisterCriteria().withUnitId(unitId)
                .withDate(today)) > 0) {
            throw new ApiException(CashStructs.Error.ALREADY_OPEN);
        }
        var opening = fields.opening();
        if (opening == null || opening < 0 || opening > MAX_AMOUNT) {
            throw new ApiException(CashStructs.Error.INVALID_AMOUNT);
        }
        var register = new CashRegister().withUnit(new Unit().withId(unitId))
                .withDate(today)
                .withOpening(opening)
                .withMovements(List.of());
        registers.insert(register);
        return AuxCashRows.summaryOf(registers.fetchById(register.id(), AuxCashRows.projection()));
    }
}

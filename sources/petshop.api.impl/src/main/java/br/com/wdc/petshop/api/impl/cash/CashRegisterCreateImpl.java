package br.com.wdc.petshop.api.impl.cash;

import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.cash.CashRegisterCreate;
import br.com.wdc.petshop.api.cash.CashStructs;
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.domain.cashregister.CashRegister;
import br.com.wdc.petshop.domain.cashregister.CashRegisterCriteria;
import br.com.wdc.petshop.domain.unit.Unit;

/** Opens today's register of one of the caller's units: one a day. */
public final class CashRegisterCreateImpl implements ApiCall<CashRegisterCreate, CashSummary> {

    /** The largest amount a register takes, in cents. */
    static final int MAX_AMOUNT = 10_000_000;

    private final ApiContext context;

    private final Repos repos;

    CashRegisterCreateImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public CashSummary run(CashRegisterCreate action) {
        this.context.requireRole(CashRegisterCreate.ROLES);
        var fields = action.register();
        var unitId = fields == null ? null : fields.unitId();
        if (unitId == null || !UserUnits.of(this.context)
                .contains(unitId)) {
            throw new ApiException(CashStructs.Error.UNIT_NOT_YOURS);
        }
        var registers = this.repos.cashRegisters();
        var today = this.context.today();
        if (registers.count(new CashRegisterCriteria()
                .withUnitId(unitId)
                .withDate(today)) > 0) {
            throw new ApiException(CashStructs.Error.ALREADY_OPEN);
        }
        var opening = fields.opening();
        if (opening == null || opening < 0 || opening > MAX_AMOUNT) {
            throw new ApiException(CashStructs.Error.INVALID_AMOUNT);
        }
        var register = new CashRegister()
                .withUnit(new Unit().withId(unitId))
                .withDate(today)
                .withOpening(opening)
                .withMovements(List.of());
        registers.insert(register);
        return AuxCashRows.summaryOf(registers.fetchById(register.id(), AuxCashRows.projection()));
    }
}

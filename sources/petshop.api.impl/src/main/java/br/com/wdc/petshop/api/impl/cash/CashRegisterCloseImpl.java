package br.com.wdc.petshop.api.impl.cash;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.util.Map;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.cash.CashRegisterClose;
import br.com.wdc.petshop.api.cash.CashStructs;
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.domain.cashregister.CashRegister;
import br.com.wdc.petshop.domain.sale.SaleCriteria;
import br.com.wdc.petshop.domain.sale.SaleStatus;

/**
 * Closes an open register with the cash counted and its difference from the expected. With draft sales on the day, only
 * when forced ({@code DRAFT_SALES}, with their count, otherwise).
 */
public final class CashRegisterCloseImpl implements ApiCall<CashRegisterClose, CashSummary> {

    private final ApiContext context;

    private final Repos repos;

    CashRegisterCloseImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public CashSummary run(CashRegisterClose action) {
        this.context.requireRole(CashRegisterClose.ROLES);
        var registers = this.repos.cashRegisters();
        var register = new AuxCashLookup(this.context).find(action.registerId());
        if (register.closing() != null) {
            throw new ApiException(CashStructs.Error.ALREADY_CLOSED);
        }
        var fields = action.closing();
        var counted = fields == null ? null : fields.counted();
        if (counted == null || counted < 0 || counted > 10 * CashRegisterCreateImpl.MAX_AMOUNT) {
            throw new ApiException(CashStructs.Error.INVALID_AMOUNT);
        }
        var drafts = new SaleCriteria()
                .withUnitId(register.unit()
                        .id())
                .withStatus(SaleStatus.DRAFT)
                .withAt(at -> at.ge(register.date()
                        .atStartOfDay()))
                .withAt(at -> at.lt(register.date()
                        .plusDays(1)
                        .atStartOfDay()));
        var count = this.repos.sales()
                .count(drafts);
        if (count > 0 && !Boolean.TRUE.equals(fields.force())) {
            throw new ApiException(CashStructs.Error.DRAFT_SALES, Map.of("count", String.valueOf(count)));
        }
        var expected = AuxCashRows.summaryOf(register)
                .expected();
        registers.update(new CashRegister()
                .withId(register.id())
                .withClosing(counted)
                .withDifference(counted - expected), register,
                new CashRegister()
                        .withClosing(PV.i32)
                        .withDifference(PV.i32));
        return AuxCashRows.summaryOf(registers.fetchById(register.id(), AuxCashRows.projection()));
    }
}

package br.com.wdc.petshop.api.impl.cash;

import java.util.Map;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.cash.CashRegisterClose;
import br.com.wdc.petshop.api.cash.CashStructs;
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.domain.cashregister.CashRegister;
import br.com.wdc.petshop.domain.cashregister.CashRegisterRepository;
import br.com.wdc.petshop.domain.sale.SaleCriteria;
import br.com.wdc.petshop.domain.sale.SaleRepository;
import br.com.wdc.petshop.domain.sale.SaleStatus;

/**
 * Closes an open register with the cash counted and its difference from the expected. With draft sales on the day, only
 * when forced ({@code DRAFT_SALES}, with their count, otherwise).
 */
public final class CashRegisterCloseImpl implements ApiImpl<CashRegisterClose, CashSummary> {

    @Override
    public CashSummary run(CashRegisterClose action, ApiContext context) {
        context.requireRole(CashRegisterClose.ROLES);
        var ambient = PetshopAmbients.of(context);
        var registers = CashRegisterRepository.BEAN.get()
                .with(ambient);
        var register = new AuxCashLookup(context).find(action.registerId());
        if (register.closing() != null) {
            throw new ApiException(CashStructs.Error.ALREADY_CLOSED);
        }
        var fields = action.closing();
        var counted = fields == null ? null : fields.counted();
        if (counted == null || counted < 0 || counted > 10 * CashRegisterCreateImpl.MAX_AMOUNT) {
            throw new ApiException(CashStructs.Error.INVALID_AMOUNT);
        }
        var drafts = new SaleCriteria().withUnitId(register.unit()
                .id())
                .withStatus(SaleStatus.DRAFT);
        drafts.at()
                .ge(register.date()
                        .atStartOfDay());
        drafts.at()
                .and()
                .lt(register.date()
                        .plusDays(1)
                        .atStartOfDay());
        var count = SaleRepository.BEAN.get()
                .with(ambient)
                .count(drafts);
        if (count > 0 && !Boolean.TRUE.equals(fields.force())) {
            throw new ApiException(CashStructs.Error.DRAFT_SALES, Map.of("count", String.valueOf(count)));
        }
        var expected = AuxCashRows.summaryOf(register)
                .expected();
        var pv = ProjectionValues.INSTANCE;
        registers.update(new CashRegister().withId(register.id())
                .withClosing(counted)
                .withDifference(counted - expected), register,
                new CashRegister().withClosing(pv.i32)
                        .withDifference(pv.i32));
        return AuxCashRows.summaryOf(registers.fetchById(register.id(), AuxCashRows.projection()));
    }
}

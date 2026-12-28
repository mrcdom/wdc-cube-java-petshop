package br.com.wdc.petshop.api.impl.cash;

import java.time.LocalDate;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.cash.CashStructs;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.domain.cashregister.CashRegister;
import br.com.wdc.petshop.domain.cashregister.CashRegisterCriteria;
import br.com.wdc.petshop.domain.cashregister.CashRegisterRepository;

/**
 * Finds a register, in the request's ambient. Shared on purpose: a payment asks for its unit's open register
 * ({@link #openRegisterOf}).
 */
public final class AuxCashLookup {

    private final ApiContext context;

    private final CashRegisterRepository registers;

    public AuxCashLookup(ApiContext context) {
        this.context = context;
        this.registers = CashRegisterRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
    }

    /** A register of the caller's units, by the row's projection; {@code REGISTER_NOT_FOUND} otherwise. */
    CashRegister find(Long registerId) {
        var register = registerId == null ? null : this.registers.fetchById(registerId, AuxCashRows.projection());
        if (register == null || !UserUnits.of(this.context)
                .contains(register.unit()
                        .id())) {
            throw new ApiException(CashStructs.Error.REGISTER_NOT_FOUND);
        }
        return register;
    }

    /** The unit's register of {@code day} while open: its key; {@code null} for none. */
    public Long openRegisterOf(long unitId, LocalDate day) {
        var found = this.registers.fetch(new CashRegisterCriteria().withUnitId(unitId)
                .withDate(day)
                .withOpen(true)
                .withProjection(new CashRegister().withId(ProjectionValues.INSTANCE.i64)), 0, 1);
        return found.isEmpty() ? null
                : found.get(0)
                        .id();
    }
}

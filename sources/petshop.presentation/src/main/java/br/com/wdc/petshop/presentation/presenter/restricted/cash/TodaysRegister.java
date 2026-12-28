package br.com.wdc.petshop.presentation.presenter.restricted.cash;

import java.time.LocalDate;

import br.com.wdc.petshop.api.cash.CashRegisterQuery;
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;
import br.com.wdc.petshop.presentation.PetshopApplication;

/** The unit's register of today while open, as the cash register's dialogs read it themselves: an address opens them first. */
public final class TodaysRegister {

    private TodaysRegister() {
    }

    /** The unit's open register of today; {@code null} for none. Off the turn. */
    public static CashSummary of(PetshopApplication app, Long unitId) {
        return app.actions()
                .run(new CashRegisterQuery().withUnitId(unitId)
                        .withDate(LocalDate.now()
                                .toString()))
                .registers()
                .stream()
                .filter(register -> register.closing() == null)
                .findFirst()
                .orElse(null);
    }
}

package br.com.wdc.petshop.api.impl.cash;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.api.cash.CashRegisterQuery;
import br.com.wdc.petshop.api.cash.CashStructs;
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.domain.cashregister.CashRegisterCriteria;
import br.com.wdc.petshop.domain.cashregister.CashRegisterRepository;

/** A unit's registers, the most recent day first: the day's, or those of the last 30 days. */
public final class CashRegisterQueryImpl implements ApiImpl<CashRegisterQuery, List<CashSummary>> {

    @Override
    public List<CashSummary> run(CashRegisterQuery action, ApiContext context) {
        context.requireUser();
        var units = UserUnits.of(context);
        var unitId = action.unitId() != null || units.isEmpty() ? action.unitId() : units.get(0);
        if (unitId == null || !units.contains(unitId)) {
            throw new ApiException(CashStructs.Error.UNIT_NOT_YOURS);
        }
        var criteria = new CashRegisterCriteria().withUnitId(unitId)
                .withOrderBy(CashRegisterCriteria.OrderBy.MOST_RECENT_FIRST);
        if (action.date() != null && !action.date()
                .isEmpty()) {
            try {
                criteria.withDate(LocalDate.parse(action.date()));
            } catch (DateTimeParseException _) {
                throw new InvalidRequestException("date: a day, YYYY-MM-DD");
            }
        } else {
            criteria.date()
                    .ge(context.today()
                            .minusDays(CashRegisterQuery.HISTORY_DAYS));
        }
        return CashRegisterRepository.BEAN.get()
                .with(PetshopAmbients.of(context))
                .fetch(criteria.withProjection(AuxCashRows.projection()), 0, AuxCashRows.MOST)
                .stream()
                .map(AuxCashRows::summaryOf)
                .toList();
    }
}

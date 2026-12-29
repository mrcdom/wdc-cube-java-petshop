package br.com.wdc.petshop.api.impl.cash;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.api.cash.CashRegisterQuery;
import br.com.wdc.petshop.api.cash.CashStructs;
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.domain.cashregister.CashRegisterCriteria;

/** A unit's registers, the most recent day first: the day's, or those of the last 30 days. */
public final class CashRegisterQueryImpl implements ApiCall<CashRegisterQuery, List<CashSummary>> {

    private final ApiContext context;

    private final Repos repos;

    CashRegisterQueryImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public List<CashSummary> run(CashRegisterQuery action) {
        this.context.requireUser();
        var units = UserUnits.of(this.context);
        var unitId = action.unitId() != null || units.isEmpty() ? action.unitId() : units.get(0);
        if (unitId == null || !units.contains(unitId)) {
            throw new ApiException(CashStructs.Error.UNIT_NOT_YOURS);
        }
        var criteria = new CashRegisterCriteria()
                .withUnitId(unitId)
                .withOrderBy(CashRegisterCriteria.OrderBy.MOST_RECENT_FIRST);
        if (action.date() != null && !action.date()
                .isEmpty()) {
            try {
                criteria.withDate(LocalDate.parse(action.date()));
            } catch (DateTimeParseException _) {
                throw new InvalidRequestException("date: a day, YYYY-MM-DD");
            }
        } else {
            criteria.withDate(date -> date.ge(this.context.today()
                    .minusDays(CashRegisterQuery.HISTORY_DAYS)));
        }
        return this.repos.cashRegisters()
                .fetch(criteria.withProjection(AuxCashRows.projection()), 0, AuxCashRows.MOST)
                .stream()
                .map(AuxCashRows::summaryOf)
                .toList();
    }
}

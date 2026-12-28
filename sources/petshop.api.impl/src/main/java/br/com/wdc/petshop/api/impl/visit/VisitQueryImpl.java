package br.com.wdc.petshop.api.impl.visit;

import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.visit.VisitQuery;
import br.com.wdc.petshop.api.visit.VisitStructs;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;
import br.com.wdc.petshop.domain.visit.VisitCriteria;
import br.com.wdc.petshop.domain.visit.VisitStatus;

/**
 * The visits of one of the caller's units in a range of days, by start, then professional. A groomer sees their own;
 * the category is the first service's, filtered on the rows.
 */
public final class VisitQueryImpl implements ApiImpl<VisitQuery, List<VisitRow>> {

    @Override
    public List<VisitRow> run(VisitQuery action, ApiContext context) {
        var user = context.requireUser();
        var unitId = UserUnits.chosen(action.unitId(), context, VisitStructs.Error.UNIT_NOT_YOURS);
        var range = AuxVisitFieldsReader.range(action.from(), action.to(), context);
        var professionalId = user.roles()
                .contains("GROOMER") ? Long.valueOf(user.userId()) : action.professionalId();
        var criteria = new VisitCriteria().withUnitId(unitId)
                .start()
                .ge(range[0].atStartOfDay())
                .start()
                .lt(range[1].plusDays(1)
                        .atStartOfDay())
                .withProfessionalId(professionalId)
                .withOrderBy(VisitCriteria.OrderBy.BY_START);
        var statuses = action.statuses();
        if (statuses != null && !statuses.isEmpty()) {
            criteria.status()
                    .in(statuses.stream()
                            .map(VisitQueryImpl::statusOf)
                            .toList());
        }
        var rows = new AuxVisitLookup(PetshopAmbients.of(context)).rows(criteria);
        var category = action.category();
        return category == null || category.isEmpty() ? rows
                : rows.stream()
                        .filter(row -> category.equals(row.category()))
                        .toList();
    }

    private static VisitStatus statusOf(String text) {
        try {
            return VisitStatus.valueOf(text);
        } catch (IllegalArgumentException | NullPointerException wrong) {
            throw new InvalidRequestException(
                    "status: SCHEDULED, CONFIRMED, IN_PROGRESS, READY, PICKED_UP or CANCELLED");
        }
    }
}

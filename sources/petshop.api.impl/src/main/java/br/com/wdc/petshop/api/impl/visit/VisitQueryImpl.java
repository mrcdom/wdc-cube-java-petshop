package br.com.wdc.petshop.api.impl.visit;

import java.util.List;

import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.domain.security.SecurityContext;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.Repos;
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
public final class VisitQueryImpl implements ApiCall<VisitQuery, List<VisitRow>> {

    private final ApiContext context;

    /** Who calls: checked before the transaction opens. */
    private final SecurityContext user;

    private final Repos repos;

    VisitQueryImpl(ApiContext context) {
        this.user = context.requireUser();
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public List<VisitRow> run(VisitQuery action) {
        var unitId = UserUnits.chosen(action.unitId(), this.context, VisitStructs.Error.UNIT_NOT_YOURS);
        var range = AuxVisitFieldsReader.range(action.from(), action.to(), VisitStructs.MAX_VISIT_DAYS, this.context);
        var professionalId = this.user.roles()
                .contains("GROOMER") ? this.user.userId() : action.professionalId();
        var criteria = new VisitCriteria()
                .withUnitId(unitId)
                .withStart(start -> start.ge(range[0].atStartOfDay()))
                .withStart(start -> start.lt(range[1].plusDays(1)
                        .atStartOfDay()))
                .withProfessionalId(professionalId)
                .withOrderBy(VisitCriteria.OrderBy.BY_START);
        var statuses = action.statuses();
        if (statuses != null && !statuses.isEmpty()) {
            criteria.withStatus(status -> status.in(Codes.as(VisitStatus.class, statuses)));
        }
        var rows = new AuxVisitLookup(this.repos).rows(criteria);
        var category = action.category();
        return category == null ? rows
                : rows.stream()
                        .filter(row -> category == row.category())
                        .toList();
    }

}

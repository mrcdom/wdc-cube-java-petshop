package br.com.wdc.petshop.api.impl.report;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.time.DayOfWeek;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.TreeMap;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.report.ReportStructs.ReportPeriod;
import br.com.wdc.petshop.api.report.VisitWeeksGet;
import br.com.wdc.petshop.api.report.VisitWeeksGet.VisitWeek;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServiceCategory;
import br.com.wdc.petshop.domain.service.ServiceCriteria;
import br.com.wdc.petshop.domain.visit.VisitStatus;

/**
 * The visits of a period (90 days when absent), not cancelled, per week (from Monday) and category of their first
 * service; a visit with no service counts as a bath, as in the TypeScript pet shop.
 */
public final class VisitWeeksGetImpl implements ApiCall<VisitWeeksGet, List<VisitWeek>> {

    private final ApiContext context;

    private final Repos repos;

    VisitWeeksGetImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public List<VisitWeek> run(VisitWeeksGet action) {
        var scope = AuxReportScope.of(action.unitId(), action.period(), ReportPeriod.DAYS90, this.context);
        var categories = new HashMap<Long, ServiceCategory>();
        this.repos.services()
                .fetch(new ServiceCriteria().withProjection(new Service()
                        .withId(PV.i64)
                        .withCategory(ServiceCategory.BATH)))
                .forEach(service -> categories.put(service.id(), service.category()));
        var weeks = new TreeMap<String, long[]>();
        for (var day : this.repos.visits()
                .countsByDay(scope.visits()
                        .withStatus(status -> status.ne(VisitStatus.CANCELLED)))) {
            var monday = day.day()
                    .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    .toString();
            var category = day.firstServiceId() == null ? null : categories.get(day.firstServiceId());
            weeks.computeIfAbsent(monday, _ -> new long[ServiceCategory.values().length])[(category == null
                    ? ServiceCategory.BATH
                    : category).ordinal()] += day.count();
        }
        return weeks.entrySet()
                .stream()
                .map(each -> new VisitWeek(each.getKey(), Arrays.stream(each.getValue())
                        .boxed()
                        .toList()))
                .toList();
    }
}

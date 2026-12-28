package br.com.wdc.petshop.api.impl.report;

import java.time.DayOfWeek;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.TreeMap;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.Blocks;
import br.com.wdc.petshop.api.report.ReportStructs.ReportPeriod;
import br.com.wdc.petshop.api.report.VisitWeeksGet;
import br.com.wdc.petshop.api.report.VisitWeeksGet.VisitWeek;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServiceCategory;
import br.com.wdc.petshop.domain.service.ServiceCriteria;
import br.com.wdc.petshop.domain.service.ServiceRepository;
import br.com.wdc.petshop.domain.visit.VisitRepository;
import br.com.wdc.petshop.domain.visit.VisitStatus;

/**
 * The visits of a period (90 days when absent), not cancelled, per week (from Monday) and category of their first
 * service; a visit with no service counts as a bath, as in the TypeScript pet shop.
 */
public final class VisitWeeksGetImpl implements ApiImpl<VisitWeeksGet, List<VisitWeek>> {

    @Override
    public List<VisitWeek> run(VisitWeeksGet action, ApiContext context) {
        var scope = AuxReportScope.of(action.unitId(), action.period(), ReportPeriod.DAYS90, context);
        var pv = ProjectionValues.INSTANCE;
        var categories = new HashMap<Long, ServiceCategory>();
        ServiceRepository.BEAN.get()
                .with(scope.ambient())
                .fetch(new ServiceCriteria().withProjection(new Service().withId(pv.i64)
                        .withCategory(ServiceCategory.BATH)), 0, Blocks.SIZE)
                .forEach(service -> categories.put(service.id(), service.category()));
        var weeks = new TreeMap<String, long[]>();
        for (var day : VisitRepository.BEAN.get()
                .with(scope.ambient())
                .countsByDay(scope.visits()
                        .status()
                        .ne(VisitStatus.CANCELLED))) {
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

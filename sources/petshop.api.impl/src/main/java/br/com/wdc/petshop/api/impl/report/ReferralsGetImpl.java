package br.com.wdc.petshop.api.impl.report;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.Blocks;
import br.com.wdc.petshop.api.report.ReferralsGet;
import br.com.wdc.petshop.api.report.ReferralsGet.Link;
import br.com.wdc.petshop.api.report.ReferralsGet.ReferralGraph;
import br.com.wdc.petshop.api.report.ReferralsGet.ReferralNode;
import br.com.wdc.petshop.api.report.ReportStructs;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.unit.Unit;

/** Who referred whom, among the customers of the unit asked or of every one of the caller's. */
public final class ReferralsGetImpl implements ApiImpl<ReferralsGet, ReferralGraph> {

    @Override
    public ReferralGraph run(ReferralsGet action, ApiContext context) {
        var scope = AuxReportScope.of(action.unitId(), null, ReportStructs.DEFAULT_PERIOD, context);
        var customers = CustomerRepository.BEAN.get()
                .with(scope.ambient());
        var pv = ProjectionValues.INSTANCE;
        var referred = Blocks.all((offset, limit) -> customers.fetch(new CustomerCriteria().unitId()
                .in(scope.units())
                .referredBy()
                .isNotNull()
                .withProjection(new Customer().withId(pv.i64)
                        .withReferredBy(new Customer().withId(pv.i64))),
                offset, limit));
        var links = referred.stream()
                .map(customer -> new Link(customer.referredBy()
                        .id(), customer.id()))
                .toList();
        var ids = new LinkedHashSet<Long>();
        links.forEach(link -> {
            ids.add(link.source());
            ids.add(link.target());
        });
        var named = new HashMap<Long, Customer>();
        var all = new ArrayList<>(ids);
        for (var offset = 0; offset < all.size(); offset += Blocks.SIZE) {
            customers.fetch(new CustomerCriteria().customerId()
                    .in(all.subList(offset, Math.min(all.size(), offset + Blocks.SIZE)))
                    .withProjection(new Customer().withId(pv.i64)
                            .withName(pv.str)
                            .withUnit(new Unit().withId(pv.i64))),
                    0, Blocks.SIZE)
                    .forEach(customer -> named.put(customer.id(), customer));
        }
        var referrals = new HashMap<Long, Long>();
        links.forEach(link -> referrals.merge(link.source(), 1L, Long::sum));
        List<ReferralNode> nodes = all.stream()
                .map(id -> {
                    var customer = named.get(id);
                    return new ReferralNode(id, customer == null ? "" : customer.name(), customer == null
                            || customer.unit() == null ? null
                                    : customer.unit()
                                            .id(),
                            referrals.getOrDefault(id, 0L));
                })
                .toList();
        return new ReferralGraph(nodes, links);
    }
}

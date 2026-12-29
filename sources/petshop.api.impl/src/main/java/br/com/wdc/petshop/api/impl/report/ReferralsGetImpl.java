package br.com.wdc.petshop.api.impl.report;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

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
        // two keys a referral: the whole network, light; the names only of whom the graph and the list show
        var referrals = customers.referrals(new CustomerCriteria().unitId()
                .in(scope.units()));
        var counts = AuxReferralNetworks.counts(referrals);
        var people = AuxReferralNetworks.people(referrals);
        var shown = AuxReferralNetworks.shown(referrals);
        var top = people.stream()
                .filter(counts::containsKey)
                .sorted(Comparator.comparing((Long id) -> counts.get(id))
                        .reversed())
                .limit(ReferralsGet.TOP)
                .toList();
        var named = namesOf(customers, shown, top);
        var links = referrals.stream()
                .filter(referral -> shown.contains(referral.referrerId()))
                .map(referral -> new Link(referral.referrerId(), referral.customerId()))
                .toList();
        // the nodes in the order the network first names them, as before
        var shownInOrder = people.stream()
                .filter(shown::contains)
                .toList();
        return new ReferralGraph(nodesOf(shownInOrder, named, counts), links, nodesOf(top, named, counts), (long) referrals
                .size(), (long) people.size());
    }

    /** The customers of {@code shown} and of {@code top}, with their names and units, by key. */
    private static Map<Long, Customer> namesOf(CustomerRepository customers, Collection<Long> shown,
            Collection<Long> top) {
        var pv = ProjectionValues.INSTANCE;
        var ids = new LinkedHashSet<>(shown);
        ids.addAll(top);
        var named = new HashMap<Long, Customer>();
        Blocks.ofKeys(new ArrayList<>(ids), block -> customers.fetch(new CustomerCriteria().customerId()
                .in(block)
                .withProjection(new Customer().withId(pv.i64)
                        .withName(pv.str)
                        .withUnit(new Unit().withId(pv.i64)))))
                .forEach(customer -> named.put(customer.id(), customer));
        return named;
    }

    private static List<ReferralNode> nodesOf(Collection<Long> ids, Map<Long, Customer> named, Map<Long, Long> counts) {
        return ids.stream()
                .map(id -> {
                    var customer = named.get(id);
                    return new ReferralNode(id, customer == null ? "" : customer.name(), customer == null
                            || customer.unit() == null ? null
                                    : customer.unit()
                                            .id(),
                            counts.getOrDefault(id, 0L));
                })
                .toList();
    }
}

package br.com.wdc.petshop.api.impl.report;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Blocks;
import br.com.wdc.petshop.api.impl.Repos;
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
public final class ReferralsGetImpl implements ApiCall<ReferralsGet, ReferralGraph> {

    private final ApiContext context;

    private final Repos repos;

    ReferralsGetImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public ReferralGraph run(ReferralsGet action) {
        var scope = AuxReportScope.of(action.unitId(), null, ReportStructs.DEFAULT_PERIOD, this.context);
        var customers = this.repos.customers();
        // two keys a referral: the whole network, light; the names only of whom the graph and the list show
        var referrals = customers.referrals(new CustomerCriteria().withUnitId(unitId -> unitId.in(scope.units())));
        var counts = AuxReferralNetworks.counts(referrals);
        var people = AuxReferralNetworks.people(referrals);
        var shown = AuxReferralNetworks.shown(referrals);
        var top = people.stream()
                .filter(counts::containsKey)
                .sorted(Comparator.comparing(counts::get, Comparator.reverseOrder()))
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
        return new ReferralGraph(nodesOf(shownInOrder, named, counts), links, nodesOf(top, named, counts),
                (long) referrals
                        .size(),
                (long) people.size());
    }

    /** The customers of {@code shown} and of {@code top}, with their names and units, by key. */
    private static Map<Long, Customer> namesOf(CustomerRepository customers, Collection<Long> shown,
            Collection<Long> top) {
        var ids = new LinkedHashSet<>(shown);
        ids.addAll(top);
        var named = new HashMap<Long, Customer>();
        Blocks.ofKeys(new ArrayList<>(ids), block -> customers.fetch(new CustomerCriteria()
                .withCustomerId(customerId -> customerId.in(block))
                .withProjection(new Customer()
                        .withId(PV.i64)
                        .withName(PV.str)
                        .withUnit(new Unit().withId(PV.i64)))))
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

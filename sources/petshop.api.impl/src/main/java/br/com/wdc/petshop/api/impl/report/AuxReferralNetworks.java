package br.com.wdc.petshop.api.impl.report;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.com.wdc.petshop.api.report.ReferralsGet;
import br.com.wdc.petshop.domain.customer.CustomerReferral;

/** The referrals' networks: the customers each referral links, and the networks the graph shows. */
final class AuxReferralNetworks {

    private AuxReferralNetworks() {
    }

    /**
     * The customers of the networks of {@link ReferralsGet#SMALLEST} or more, the largest first, up to
     * {@link ReferralsGet#MOST}; a network that does not fit whole is left out.
     */
    static Set<Long> shown(List<CustomerReferral> referrals) {
        var neighbors = new HashMap<Long, List<Long>>();
        for (var referral : referrals) {
            neighbors.computeIfAbsent(referral.referrerId(), _ -> new ArrayList<>())
                    .add(referral.customerId());
            neighbors.computeIfAbsent(referral.customerId(), _ -> new ArrayList<>())
                    .add(referral.referrerId());
        }
        var seen = new LinkedHashSet<Long>();
        var networks = new ArrayList<List<Long>>();
        for (var start : people(referrals)) {
            if (seen.add(start)) {
                var network = networkOf(start, neighbors, seen);
                if (network.size() >= ReferralsGet.SMALLEST) {
                    networks.add(network);
                }
            }
        }
        networks.sort(Comparator.<List<Long>>comparingInt(List::size)
                .reversed());
        var ids = new LinkedHashSet<Long>();
        for (var network : networks) {
            if (ids.size() + network.size() > ReferralsGet.MOST) {
                break;
            }
            ids.addAll(network);
        }
        return ids;
    }

    /** The customers the referrals link, each once, in the order they first appear. */
    static Set<Long> people(List<CustomerReferral> referrals) {
        var ids = new LinkedHashSet<Long>();
        for (var referral : referrals) {
            ids.add(referral.referrerId());
            ids.add(referral.customerId());
        }
        return ids;
    }

    /** How many each customer referred. */
    static Map<Long, Long> counts(List<CustomerReferral> referrals) {
        var counts = new HashMap<Long, Long>();
        referrals.forEach(referral -> counts.merge(referral.referrerId(), 1L, Long::sum));
        return counts;
    }

    /** The customers linked to {@code start}, it included, each marked in {@code seen}. */
    private static List<Long> networkOf(long start, Map<Long, List<Long>> neighbors, Set<Long> seen) {
        var network = new ArrayList<Long>();
        var stack = new ArrayDeque<Long>();
        stack.push(start);
        while (!stack.isEmpty()) {
            var id = stack.pop();
            network.add(id);
            for (var next : neighbors.getOrDefault(id, List.of())) {
                if (seen.add(next)) {
                    stack.push(next);
                }
            }
        }
        return network;
    }
}

package br.com.wdc.petshop.api.impl.report;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.report.ReportStructs;
import br.com.wdc.petshop.api.report.ReportStructs.ReportNode;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductCriteria;
import br.com.wdc.petshop.domain.product.ProductRepository;
import br.com.wdc.petshop.domain.sale.SaleCriteria;
import br.com.wdc.petshop.domain.sale.SaleStatus;
import br.com.wdc.petshop.domain.visit.VisitCriteria;

/**
 * What a report reads: the units (the one asked, one of the caller's, or every one of theirs), the period's days, and
 * the criteria of their paid sales and visits; and the trees' pruning, as the TypeScript pet shop's
 * {@code report_mapping}.
 */
record ReportScope(List<Long> units, LocalDate from, LocalDate to, PetshopAmbient ambient) {

    /** The most rows a read of names brings. */
    static final int BLOCK = 1000;

    /** The units asked, the period (its default when absent), today the last day. */
    static ReportScope of(Long unitId, String period, String defaultPeriod, ApiContext context) {
        context.requireUser();
        var mine = UserUnits.of(context);
        if (unitId != null && !mine.contains(unitId)) {
            throw new ApiException(ReportStructs.Error.UNIT_NOT_YOURS);
        }
        var today = context.today();
        var asked = period == null || period.isEmpty() ? defaultPeriod : period;
        return new ReportScope(unitId != null ? List.of(unitId) : mine, start(asked, today), today, PetshopAmbients.of(
                context));
    }

    /** The first day of a period ending {@code today}. */
    static LocalDate start(String period, LocalDate today) {
        return switch (period) {
        case "today" -> today;
        case "7d" -> today.minusDays(6);
        case "30d" -> today.minusDays(29);
        case "month" -> today.withDayOfMonth(1);
        case "90d" -> today.minusDays(89);
        case "6m" -> today.minusDays(182);
        default -> throw new InvalidRequestException("period: one of " + ReportStructs.PERIODS);
        };
    }

    /** The paid sales of the units in the period. */
    SaleCriteria paidSales() {
        return new SaleCriteria().unitId()
                .in(this.units)
                .withStatus(SaleStatus.PAID)
                .at()
                .ge(this.from.atStartOfDay())
                .at()
                .lt(this.to.plusDays(1)
                        .atStartOfDay());
    }

    /** The visits of the units in the period. */
    VisitCriteria visits() {
        return new VisitCriteria().unitId()
                .in(this.units)
                .start()
                .ge(this.from.atStartOfDay())
                .start()
                .lt(this.to.plusDays(1)
                        .atStartOfDay());
    }

    /** The products' names, by key, in the request's language. */
    Map<Long, String> productNames(List<Long> ids) {
        var names = new HashMap<Long, String>();
        if (ids.isEmpty()) {
            return names;
        }
        var pv = ProjectionValues.INSTANCE;
        var products = ProductRepository.BEAN.get()
                .with(this.ambient);
        for (var offset = 0; offset < ids.size(); offset += BLOCK) {
            var block = ids.subList(offset, Math.min(ids.size(), offset + BLOCK));
            products.fetch(new ProductCriteria().productId()
                    .in(block)
                    .withProjection(new Product().withId(pv.i64)
                            .withName(pv.str)), 0, BLOCK)
                    .forEach(product -> names.put(product.id(), product.name() == null ? "" : product.name()));
        }
        return names;
    }

    /** Every row a read brings, block by block under the repositories' cap. */
    static <E> List<E> all(java.util.function.BiFunction<Integer, Integer, List<E>> fetch) {
        var rows = new ArrayList<E>();
        for (var offset = 0;; offset += BLOCK) {
            var block = fetch.apply(offset, BLOCK);
            rows.addAll(block);
            if (block.size() < BLOCK) {
                return rows;
            }
        }
    }

    /** A node. */
    static ReportNode node(String id, String kind, String name, long value, List<ReportNode> children) {
        return new ReportNode(id, kind, name, value, null, children);
    }

    /** The tree with its children by value, those of no value left out, and a node's value its children's sum. */
    static ReportNode prune(ReportNode node) {
        if (node.children() == null || node.children()
                .isEmpty()) {
            return node;
        }
        var children = new ArrayList<ReportNode>();
        for (var child : node.children()) {
            var pruned = prune(child);
            if (pruned.value() > 0) {
                children.add(pruned);
            }
        }
        children.sort(Comparator.comparing(ReportNode::value)
                .reversed());
        var value = node.value() != null && node.value() > 0 ? node.value()
                : children.stream()
                        .mapToLong(ReportNode::value)
                        .sum();
        return new ReportNode(node.id(), node.kind(), node.name(), value, node.customers(), List.copyOf(children));
    }
}

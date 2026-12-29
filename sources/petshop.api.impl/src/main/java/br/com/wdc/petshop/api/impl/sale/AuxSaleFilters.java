package br.com.wdc.petshop.api.impl.sale;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleSort;
import br.com.wdc.petshop.domain.sale.PaymentMethod;
import br.com.wdc.petshop.domain.sale.SaleCriteria;
import br.com.wdc.petshop.domain.sale.SaleDayTotals;
import br.com.wdc.petshop.domain.sale.SaleRepository;
import br.com.wdc.petshop.domain.sale.SaleStatus;

/**
 * The sales' list and export as the request asks them: the unit (one of the caller's), the period or days, the seller,
 * the customer, the method, the status, the search and the order; and the paid ones' total.
 */
final class AuxSaleFilters {

    private AuxSaleFilters() {
    }

    /** The filters of a query, as its actions give them. */
    record Filters(Long unitId, SaleStructs.SalePeriod period, String from, String to, Long sellerId, SaleStructs.PaymentMethod method, SaleStructs.SaleStatus status,
            Long customerId, String search, List<SortTerm<SaleSort>> sort) {
    }

    /** The sales of the filters, the search aside, of every status but the one asked ({@code null}: every one). */
    record Query(SaleCriteria withSearch, SaleCriteria paidBeforeSearch) {
    }

    /**
     * The query's criteria: of its unit (one of the caller's) or of all the caller's, its period or days, seller,
     * customer, method, status (every one but drafts when none), the search; and the paid ones before the search.
     */
    static Query query(Filters filters, ApiContext context) {
        var units = UserUnits.of(context);
        if (filters.unitId() != null && !units.contains(filters.unitId())) {
            throw new ApiException(SaleStructs.Error.UNIT_NOT_YOURS);
        }
        var scope = filters.unitId() != null ? List.of(filters.unitId()) : units;
        var today = context.today();
        var from = day(filters.from(), "from");
        if (from == null && filters.period() != null) {
            from = filters.period()
                    .firstDay(today);
        }
        var to = day(filters.to(), "to");
        var method = Codes.as(PaymentMethod.class, filters.method());
        var status = Codes.as(SaleStatus.class, filters.status());
        var first = from;
        var next = to == null ? null : to.plusDays(1);
        java.util.function.Supplier<SaleCriteria> base = () -> {
            var criteria = new SaleCriteria();
            criteria.unitId()
                    .in(scope);
            if (first != null) {
                criteria.at()
                        .and()
                        .ge(first.atStartOfDay());
            }
            if (next != null) {
                criteria.at()
                        .and()
                        .lt(next.atStartOfDay());
            }
            return criteria.withSellerId(filters.sellerId())
                    .withCustomerId(filters.customerId())
                    .withPaymentMethod(method);
        };
        var withSearch = base.get()
                .withSearch(filters.search());
        if (status != null) {
            withSearch.withStatus(status);
        } else {
            withSearch.status()
                    .ne(SaleStatus.DRAFT);
        }
        withSearch.withSortBy(orderOf(filters.sort()));
        var paid = status == null || status == SaleStatus.PAID ? base.get()
                .withStatus(SaleStatus.PAID) : null;
        return new Query(withSearch, paid);
    }

    /** The paid ones' total; 0 when the status asked for is another. */
    static int paidSum(SaleRepository sales, SaleCriteria paid) {
        if (paid == null) {
            return 0;
        }
        return (int) sales.totalsByDay(paid)
                .stream()
                .mapToLong(SaleDayTotals::total)
                .sum();
    }

    /** The order asked, the newest first when none: the contract refused a term that does not read. */
    static List<SortTerm<SaleCriteria.Field>> orderOf(List<SortTerm<SaleSort>> sort) {
        var order = SortTerm.as(sort, SaleCriteria.Field.class);
        return order.isEmpty() ? List.of(SortTerm.desc(SaleCriteria.Field.AT)) : order;
    }

    private static LocalDate day(String text, String name) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException _) {
            throw new InvalidRequestException(name + ": a day, YYYY-MM-DD");
        }
    }

}

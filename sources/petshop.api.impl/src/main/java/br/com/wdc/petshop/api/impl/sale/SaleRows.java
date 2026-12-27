package br.com.wdc.petshop.api.impl.sale;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.api.sale.SaleStructs.Payment;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleDetail;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleItemDetail;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleSummary;
import br.com.wdc.petshop.domain.SortTerm;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.sale.PaymentMethod;
import br.com.wdc.petshop.domain.sale.Sale;
import br.com.wdc.petshop.domain.sale.SaleCriteria;
import br.com.wdc.petshop.domain.sale.SaleItem;
import br.com.wdc.petshop.domain.sale.SaleItemKind;
import br.com.wdc.petshop.domain.sale.SalePayment;
import br.com.wdc.petshop.domain.sale.SaleRepository;
import br.com.wdc.petshop.domain.sale.SaleStatus;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.unit.Unit;

/** A sale as the actions of the subject {@code sale} answer it, and the filters the list and the export share. */
public final class SaleRows {

    static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    /** The most terms an order takes. */
    static final int MAX_SORT_TERMS = 4;

    private SaleRows() {
    }

    /** The filters of a query, as its actions give them. */
    record Filters(Long unitId, String period, String from, String to, Long sellerId, String method, String status,
            Long customerId, String search, List<String> sort) {
    }

    /** The sales of the filters, the search aside, of every status but the one asked ({@code null}: every one). */
    record Query(SaleCriteria withSearch, SaleCriteria paidBeforeSearch) {
    }

    /** The detail's projection: the row's, and the items with their product's or service's name. */
    static Sale detailProjection(SaleRepository sales) {
        var pv = ProjectionValues.INSTANCE;
        return sales.rowProjection()
                .withItems(pv.singletonList(new SaleItem().withKind(SaleItemKind.PRODUCT)
                        .withRefId(pv.i64)
                        .withProduct(new Product().withId(pv.i64)
                                .withName(pv.str))
                        .withService(new Service().withId(pv.i64)
                                .withName(pv.str))
                        .withQuantity(pv.i32)
                        .withPrice(pv.i32)
                        .withDiscount(pv.i32), null));
    }

    static SaleSummary summaryOf(Sale sale) {
        var payments = sale.payments() == null ? List.<SalePayment>of() : sale.payments();
        return new SaleSummary(sale.id(), sale.unit() == null ? null : sale.unit()
                .id(), sale.unit() == null ? "" : text(sale.unit()
                        .name()),
                sale.seller() == null ? null : sale.seller()
                        .id(),
                sale.seller() == null ? "" : text(sale.seller()
                        .name()),
                sale.customer() == null ? null : sale.customer()
                        .id(),
                sale.customer() == null ? "" : text(sale.customer()
                        .name()),
                sale.status()
                        .name(),
                sale.total(), sale.at() == null ? "" : MINUTE.format(sale.at()), sale.itemCount() == null ? 0
                        : sale.itemCount(),
                payments.stream()
                        .map(payment -> new Payment(payment.method()
                                .name(), payment.amount(), payment.installments()))
                        .toList(),
                payments.stream()
                        .map(payment -> payment.method()
                                .name())
                        .distinct()
                        .toList());
    }

    static SaleDetail detailOf(Sale sale) {
        var items = sale.items() == null ? List.<SaleItem>of() : sale.items();
        return new SaleDetail(summaryOf(sale), items.stream()
                .map(item -> new SaleItemDetail(item.kind()
                        .name(), item.refId(), nameOf(item), item.quantity(), item.price(), item.discount(), item
                                .price() * item.quantity() - item.discount()))
                .toList());
    }

    /** The name of an item's product or service, in the request's language. */
    static String nameOf(SaleItem item) {
        if (item.kind() == SaleItemKind.SERVICE) {
            return item.service() == null ? "" : text(item.service()
                    .name());
        }
        return item.product() == null ? "" : text(item.product()
                .name());
    }

    /** A sale of the caller's units, by the projection; {@code SALE_NOT_FOUND} otherwise. */
    static Sale find(SaleRepository sales, Long saleId, Sale projection, ApiContext context) {
        var sale = saleId == null ? null
                : sales.fetchById(saleId, projection.withUnit(projection.unit() != null ? projection.unit()
                        : new Unit().withId(ProjectionValues.INSTANCE.i64)));
        if (sale == null || sale.unit() == null || !UserUnits.of(context)
                .contains(sale.unit()
                        .id())) {
            throw new ApiException(SaleStructs.Error.SALE_NOT_FOUND);
        }
        return sale;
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
        if (from == null && filters.period() != null && !filters.period()
                .isEmpty()) {
            from = periodStart(filters.period(), today);
        }
        var to = day(filters.to(), "to");
        var method = filters.method() == null || filters.method()
                .isEmpty() ? null : choice(PaymentMethod.class, filters.method(), "method");
        var status = filters.status() == null || filters.status()
                .isEmpty() ? null : choice(SaleStatus.class, filters.status(), "status");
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
                .mapToLong(totals -> totals.total())
                .sum();
    }

    /** The first day of a period ending {@code today}. */
    static LocalDate periodStart(String period, LocalDate today) {
        return switch (period) {
        case "today" -> today;
        case "7d" -> today.minusDays(6);
        case "30d" -> today.minusDays(29);
        case "month" -> today.withDayOfMonth(1);
        case "90d" -> today.minusDays(89);
        case "6m" -> today.minusDays(182);
        default -> throw new InvalidRequestException("period: one of " + SaleStructs.PERIODS);
        };
    }

    /** The order of the request; the most recent first when none. An unknown field is an invalid input. */
    static List<SortTerm<SaleCriteria.Field>> orderOf(List<String> sort) {
        var terms = new ArrayList<SortTerm<SaleCriteria.Field>>();
        for (var term : sort == null ? List.<String>of() : sort) {
            var parts = term.split(":", -1);
            var direction = parts.length > 1 ? parts[1] : "asc";
            if (!SaleStructs.SORT_FIELDS.contains(parts[0]) || !(direction.equals("asc") || direction.equals(
                    "desc"))) {
                throw new InvalidRequestException("sort: field:asc or field:desc, the field one of "
                        + SaleStructs.SORT_FIELDS);
            }
            var field = switch (parts[0]) {
            case "id" -> SaleCriteria.Field.ID;
            case "total" -> SaleCriteria.Field.TOTAL;
            case "sellerName" -> SaleCriteria.Field.SELLER_NAME;
            case "customerName" -> SaleCriteria.Field.CUSTOMER_NAME;
            case "unitName" -> SaleCriteria.Field.UNIT_NAME;
            case "itemCount" -> SaleCriteria.Field.ITEM_COUNT;
            case "status" -> SaleCriteria.Field.STATUS;
            default -> SaleCriteria.Field.AT;
            };
            terms.add(direction.equals("desc") ? SortTerm.desc(field) : SortTerm.asc(field));
        }
        if (terms.size() > MAX_SORT_TERMS) {
            throw new InvalidRequestException("sort: at most " + MAX_SORT_TERMS + " terms");
        }
        return terms.isEmpty() ? List.of(SortTerm.desc(SaleCriteria.Field.AT)) : terms;
    }

    private static LocalDate day(String text, String name) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException wrong) {
            throw new InvalidRequestException(name + ": a day, YYYY-MM-DD");
        }
    }

    private static <E extends Enum<E>> E choice(Class<E> type, String text, String name) {
        try {
            return Enum.valueOf(type, text);
        } catch (IllegalArgumentException wrong) {
            throw new InvalidRequestException(name + ": one of " + java.util.Arrays.toString(type.getEnumConstants()));
        }
    }

    static String text(String value) {
        return value == null ? "" : value;
    }
}

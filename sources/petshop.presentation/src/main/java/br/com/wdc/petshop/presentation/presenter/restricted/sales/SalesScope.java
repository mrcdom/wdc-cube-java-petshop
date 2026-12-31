package br.com.wdc.petshop.presentation.presenter.restricted.sales;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.cube.DownloadProp;
import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.sale.SaleStructs.PaymentMethod;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleSort;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleStatus;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.presentation.component.periodpicker.Period;

/**
 * The sales of the unit being worked in ({@link SalesPresenter}): the period (a component), the seller and the method,
 * the page and the order (in the address), the page's rows, how many there are and the paid ones' sum, and the CSV
 * export. The view words and formats what it draws (the methods, the statuses, the money, the dates).
 */
public class SalesScope extends Scope {

    public static final String CLASS_ID = "741dd0496487";

    /** The period picker (a component). */
    public final Prop<Scope> periodPicker = prop("periodPicker");

    public final Prop<Period> period = prop("period", SalesKeys.DEFAULT_PERIOD);

    /** The seller filter; {@code null}: every one. */
    public final Prop<Long> seller = prop("seller");

    /** The method filter (CASH, PIX, DEBIT, CREDIT, ON_ACCOUNT); {@code null}: every one. */
    public final Prop<PaymentMethod> method = prop("method");

    /** The methods the filter offers, in their order. */
    public final Prop<List<PaymentMethod>> methods = prop("methods", List.of());

    /** The page, from 1. */
    public final Prop<Integer> page = prop("page", 1);

    /** Rows per page. */
    public final Prop<Integer> pageSize = prop("pageSize", SalesPresenter.PAGE_SIZE);

    /** The order in force: {@code field:asc} or {@code field:desc} terms. */
    public final Prop<List<SortTerm<SaleSort>>> sort = prop("sort", SalesKeys.DEFAULT_SORT);

    /** The unit's sellers, by name. */
    public final Prop<List<SellerOption>> sellers = prop("sellers", List.of());

    public final Prop<List<Row>> rows = prop("rows", List.of());

    /** How many sales the query has. */
    public final Prop<Integer> total = prop("total", 0);

    /** The paid ones' total, in cents. */
    public final Prop<Integer> sum = prop("sum", 0);

    public final Prop<Boolean> loading = prop("loading", false);

    /** Why the page did not come; the view offers to try again. */
    public final ErrorProp<Message> error = errorProp("error");

    /** An export is on its way. */
    public final Prop<Boolean> exporting = prop("exporting", false);

    /** How the last export went. */
    public final Prop<Message> exportNote = prop("exportNote");

    /** The CSV to save, once. */
    public final DownloadProp export = downloadProp("export");

    /** Filters by a seller; none, or 0, for every one. */
    public final EventOf<Long> onSeller = eventOf(1, FormParam.asLong("p.sellerId"));

    /** Filters by a method; empty for every one. */
    public final EventOf<PaymentMethod> onMethod = eventOf(2, FormParam.asEnum("p.method", PaymentMethod.class));

    /** Sorts by the terms, comma-separated ({@code total:desc}), from the first page. */
    public final EventOf<List<SortTerm<SaleSort>>> onSort = eventOf(3, FormParam.asSort("p.sort", SaleSort.class));

    /** Goes to a page, from 1. */
    public final EventOf<Integer> onPage = eventOf(4, FormParam.asInt("p.page"));

    /** Opens a sale, in a dialog. */
    public final EventOf<Long> onOpen = eventOf(5, FormParam.asLong("p.saleId"));

    /** Exports every sale of the query as CSV. */
    public final Event onExport = event(6);

    public final Event onRetry = event(7);

    /** A seller the filter offers. */
    public static final class SellerOption {

        public Long id;

        public String name;

        public SellerOption() {
        }

        public SellerOption(Long id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof SellerOption that && Objects.equals(this.id, that.id) && Objects.equals(this.name,
                    that.name);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name);
        }
    }

    /** A sale of the page. */
    public static final class Row {

        public Long id;

        /** When it was made, {@code YYYY-MM-DDTHH:MM}. */
        public String at;

        /** Empty for none. */
        public String customerName;

        public String sellerName;

        /** The sum of its items' quantities. */
        public Integer itemCount;

        /** The methods it was paid with, each once. */
        public List<PaymentMethod> methods;

        /** The most installments of a payment; 1 for none. */
        public Integer installments;

        /** DRAFT, PAID or CANCELLED. */
        public SaleStatus status;

        /** In cents. */
        public Integer total;

        public Row() {
        }

        public Row(Long id, String at, String customerName, String sellerName, Integer itemCount,
                List<PaymentMethod> methods, Integer installments, SaleStatus status, Integer total) {
            this.id = id;
            this.at = at;
            this.customerName = customerName;
            this.sellerName = sellerName;
            this.itemCount = itemCount;
            this.methods = methods;
            this.installments = installments;
            this.status = status;
            this.total = total;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Row that && Objects.equals(this.id, that.id) && Objects.equals(this.at, that.at)
                    && Objects.equals(this.customerName, that.customerName) && Objects.equals(this.sellerName,
                            that.sellerName)
                    && Objects.equals(this.itemCount, that.itemCount) && Objects.equals(
                            this.methods, that.methods)
                    && Objects.equals(this.installments,
                            that.installments)
                    && Objects.equals(this.status, that.status)
                    && Objects.equals(this.total, that.total);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.at, this.customerName, this.sellerName, this.itemCount, this.methods,
                    this.installments, this.status, this.total);
        }
    }
}

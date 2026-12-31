package br.com.wdc.petshop.presentation.presenter.restricted.suppliers.list;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/**
 * The suppliers' list ({@link SupplierListPresenter}), by name: the search and the page (the section's state) and the
 * page's rows. The view words and formats what it draws (the CNPJ, the phone, the lead time).
 */
public class SupplierListScope extends Scope {

    public static final String CLASS_ID = "c5c6ac4a58e2";

    /** The search applied; empty for none. */
    public final Prop<String> search = prop("search", "");

    /** The page, from 1. */
    public final Prop<Integer> page = prop("page", 1);

    /** Rows per page. */
    public final Prop<Integer> pageSize = prop("pageSize", SupplierListPresenter.PAGE_SIZE);

    public final Prop<List<Row>> rows = prop("rows", List.of());

    /** The suppliers the search finds. */
    public final Prop<Integer> total = prop("total", 0);

    public final Prop<Boolean> loading = prop("loading", false);

    /** Why the page did not come; the view offers to try again. */
    public final ErrorProp<Message> error = errorProp("error");

    /** Searches for what the user typed (Enter). */
    public final EventOf<String> onSearch = eventOf(1, FormParam.asString("p.text"));

    public final Event onClearSearch = event(2);

    /** Goes to a page, from 1. */
    public final EventOf<Integer> onPage = eventOf(3, FormParam.asInt("p.page"));

    public final Event onRetry = event(4);

    /** Opens the registration of a new supplier. */
    public final Event onNew = event(5);

    /** Opens a supplier's record. */
    public final EventOf<Long> onOpen = eventOf(6, FormParam.asLong("p.supplierId"));

    /** A supplier of the page. */
    public static final class Row {

        public Long id;

        public String name;

        /** Digits only. */
        public String cnpj;

        /** The first contact's name; empty when none. */
        public String contact;

        /** The first contact's phone, digits only; empty when none. */
        public String phone;

        /** In days. */
        public Integer leadDays;

        public Integer productCount;

        /** Its purchase orders not received yet. */
        public Integer openOrders;

        public Row() {
        }

        public Row(Long id, String name, String cnpj, String contact, String phone, Integer leadDays,
                Integer productCount, Integer openOrders) {
            this.id = id;
            this.name = name;
            this.cnpj = cnpj;
            this.contact = contact;
            this.phone = phone;
            this.leadDays = leadDays;
            this.productCount = productCount;
            this.openOrders = openOrders;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Row that && Objects.equals(this.id, that.id) && Objects.equals(this.name,
                    that.name) && Objects.equals(this.cnpj, that.cnpj) && Objects.equals(this.contact, that.contact)
                    && Objects.equals(this.phone, that.phone) && Objects.equals(this.leadDays, that.leadDays)
                    && Objects.equals(this.productCount, that.productCount) && Objects.equals(this.openOrders,
                            that.openOrders);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name, this.cnpj, this.contact, this.phone, this.leadDays,
                    this.productCount, this.openOrders);
        }
    }
}

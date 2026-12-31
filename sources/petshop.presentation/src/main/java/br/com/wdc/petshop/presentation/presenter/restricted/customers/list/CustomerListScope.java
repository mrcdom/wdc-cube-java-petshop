package br.com.wdc.petshop.presentation.presenter.restricted.customers.list;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerSituation;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerSort;
import br.com.wdc.petshop.i18n.Message;

/**
 * The customers' list ({@link CustomerListPresenter}): the filters, the page and the order (the section's state), the
 * page's rows, and each filter's counts under the other filters. The view words and formats what it draws (the
 * situations, the CPF, the money, the dates).
 */
public class CustomerListScope extends Scope {

    public static final String CLASS_ID = "c4e81a2f6b07";

    /** The search applied; empty for none. */
    public final Prop<String> search = prop("search", "");

    /** ACTIVE, INACTIVE or DEBTOR; {@code null} for every one. */
    public final Prop<CustomerSituation> situation = prop("situation");

    /** The unit filter; {@code null} for every unit. */
    public final Prop<Long> unit = prop("unit");

    /** The page, from 1. */
    public final Prop<Integer> page = prop("page", 1);

    /** Rows per page. */
    public final Prop<Integer> pageSize = prop("pageSize", CustomerListPresenter.PAGE_SIZE);

    /** The order: {@code field:asc} or {@code field:desc} terms; empty: by name. */
    public final Prop<List<SortTerm<CustomerSort>>> sort = prop("sort", List.of());

    public final Prop<List<Row>> rows = prop("rows", List.of());

    /** The customers the filters select. */
    public final Prop<Integer> total = prop("total", 0);

    public final Prop<Boolean> loading = prop("loading", false);

    /** Why the page did not come; the view offers to try again. */
    public final ErrorProp<Message> error = errorProp("error");

    /** The profile registers customers. */
    public final Prop<Boolean> canCreate = prop("canCreate", false);

    /** Each situation's customers under the other filters, in the filter's order; empty while unknown. */
    public final Prop<List<SituationCount>> situationCounts = prop("situationCounts", List.of());

    /** The units the filter offers, by name, with their customers under the other filters ({@code null}: unknown). */
    public final Prop<List<UnitChoice>> units = prop("units", List.of());

    /** Searches for what the user typed (the view waits for the typing to stop, or Enter). */
    public final EventOf<String> onSearch = eventOf(1, FormParam.asString("p.text"));

    /** Filters by a situation; empty for every one. */
    public final EventOf<CustomerSituation> onSituation = eventOf(2,
            FormParam.asEnum("p.situation", CustomerSituation.class));

    /** Filters by a unit; none, or 0, for every unit. */
    public final EventOf<Long> onUnit = eventOf(3, FormParam.asLong("p.unitId"));

    /** Sorts by the terms, comma-separated ({@code balance:desc,name:asc}), from the first page. */
    public final EventOf<List<SortTerm<CustomerSort>>> onSort = eventOf(4,
            FormParam.asSort("p.sort", CustomerSort.class));

    /** Goes to a page, from 1. */
    public final EventOf<Integer> onPage = eventOf(5, FormParam.asInt("p.page"));

    public final Event onClearFilters = event(6);

    public final Event onRetry = event(7);

    /** Opens the registration of a new customer. */
    public final Event onNew = event(8);

    /** Opens a row's record. */
    public final EventOf<Long> onOpen = eventOf(9, FormParam.asLong("p.customerId"));

    /** A customer of the page. */
    public static final class Row {

        public Long id;

        public String name;

        /** Digits only. */
        public String cpf;

        /** The main phone, digits only; empty when none. */
        public String phone;

        public String email;

        public String unitName;

        public Integer petCount;

        /** ACTIVE, INACTIVE or DEBTOR. */
        public CustomerSituation situation;

        /** In cents: negative is a debt. */
        public Integer balance;

        /** When they registered, {@code YYYY-MM-DDTHH:MM}. */
        public String createdAt;

        public Row() {
        }

        public Row(Long id, String name, String cpf, String phone, String email, String unitName, Integer petCount,
                CustomerSituation situation, Integer balance, String createdAt) {
            this.id = id;
            this.name = name;
            this.cpf = cpf;
            this.phone = phone;
            this.email = email;
            this.unitName = unitName;
            this.petCount = petCount;
            this.situation = situation;
            this.balance = balance;
            this.createdAt = createdAt;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Row that && Objects.equals(this.id, that.id) && Objects.equals(this.name,
                    that.name) && Objects.equals(this.cpf, that.cpf) && Objects.equals(this.phone, that.phone)
                    && Objects.equals(this.email, that.email) && Objects.equals(this.unitName, that.unitName)
                    && Objects.equals(this.petCount, that.petCount) && Objects.equals(this.situation, that.situation)
                    && Objects.equals(this.balance, that.balance) && Objects.equals(this.createdAt, that.createdAt);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name, this.cpf, this.phone, this.email, this.unitName, this.petCount,
                    this.situation, this.balance, this.createdAt);
        }
    }

    /** A situation's customers. */
    public static final class SituationCount {

        public CustomerSituation situation;

        public Integer count;

        public SituationCount() {
        }

        public SituationCount(CustomerSituation situation, Integer count) {
            this.situation = situation;
            this.count = count;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof SituationCount that && Objects.equals(this.situation, that.situation) && Objects
                    .equals(this.count, that.count);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.situation, this.count);
        }
    }

    /** A unit the filter offers. */
    public static final class UnitChoice {

        public Long id;

        public String name;

        /** Its customers under the other filters; {@code null} while unknown. */
        public Integer count;

        public UnitChoice() {
        }

        public UnitChoice(Long id, String name, Integer count) {
            this.id = id;
            this.name = name;
            this.count = count;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof UnitChoice that && Objects.equals(this.id, that.id) && Objects.equals(this.name,
                    that.name) && Objects.equals(this.count, that.count);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name, this.count);
        }
    }
}

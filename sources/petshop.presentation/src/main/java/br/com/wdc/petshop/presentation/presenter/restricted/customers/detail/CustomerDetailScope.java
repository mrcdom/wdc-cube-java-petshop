package br.com.wdc.petshop.presentation.presenter.restricted.customers.detail;

import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerSituation;
import br.com.wdc.petshop.i18n.Message;

/**
 * A customer's record ({@link CustomerDetailPresenter}): the header, the tabs, and the tab on show, whose scope its own
 * presenter fills.
 */
public class CustomerDetailScope extends Scope {

    public static final String CLASS_ID = "5e0b93d7a2f8";

    /** The customer of the address; {@code null} when it carries none. */
    public final Prop<Long> customer = prop("customer");

    /** The header; {@code null} until the customer comes. */
    public final Prop<Card> card = prop("card");

    public final Prop<Boolean> loading = prop("loading", false);

    /** The customer did not come, or does not exist; the view offers to try again. */
    public final ErrorProp<Message> error = errorProp("error");

    /** The tab on show. */
    public final Prop<CustomerDetailTab> tab = prop("tab", CustomerDetailTab.DATA);

    /** The scope of the tab on show. */
    public final Prop<Scope> tabBody = prop("tabBody");

    /** The pet record, when open: drawn in place of the tabs. */
    public final Prop<Scope> child = prop("child");

    /** The profile deletes customers. */
    public final Prop<Boolean> canDelete = prop("canDelete", false);

    /** The live tabs, by name: control state, which does not go to the view; replaced, never changed in place. */
    public final transient Prop<Map<CustomerDetailTab, CustomerTab>> tabs = prop("tabs", Map.of());

    /** The customer at hand, as the actions answered it. */
    public final transient Prop<CustomerRow> row = prop("row");

    /** Shows another tab: the same place, the same history entry. */
    public final EventOf<CustomerDetailTab> onSelectTab = eventOf(1,
            FormParam.asEnum("p.tab", CustomerDetailTab.class));

    /** Back to the list, as it was. */
    public final Event onBack = event(2);

    /** Asks for the deletion (a dialog over the record). */
    public final Event onDelete = event(3);

    public final Event onRetry = event(4);

    /** The record's header. */
    public static final class Card {

        public Long id;

        public String name;

        /** Digits only. */
        public String cpf;

        /** The main phone, digits only; empty when none. */
        public String phone;

        public String email;

        public String unitName;

        /** When they registered, {@code YYYY-MM-DDTHH:MM}. */
        public String createdAt;

        /** ACTIVE, INACTIVE or DEBTOR. */
        public CustomerSituation situation;

        /** In cents: negative is a debt. */
        public Integer balance;

        public Integer petCount;

        public Boolean marketing;

        public Card() {
        }

        public Card(CustomerRow row) {
            this.id = row.id();
            this.name = row.name();
            this.cpf = row.cpf();
            this.phone = row.phones()
                    .isEmpty() ? ""
                            : row.phones()
                                    .get(0);
            this.email = row.email();
            this.unitName = row.unitName();
            this.createdAt = row.createdAt();
            this.situation = row.situation();
            this.balance = row.balance();
            this.petCount = row.petCount();
            this.marketing = row.marketing();
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Card that && Objects.equals(this.id, that.id) && Objects.equals(this.name,
                    that.name) && Objects.equals(this.cpf, that.cpf) && Objects.equals(this.phone, that.phone)
                    && Objects.equals(this.email, that.email) && Objects.equals(this.unitName, that.unitName)
                    && Objects.equals(this.createdAt, that.createdAt) && Objects.equals(this.situation,
                            that.situation)
                    && Objects.equals(this.balance, that.balance) && Objects.equals(
                            this.petCount, that.petCount)
                    && Objects.equals(this.marketing, that.marketing);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name, this.cpf, this.phone, this.email, this.unitName, this.createdAt,
                    this.situation, this.balance, this.petCount, this.marketing);
        }
    }
}

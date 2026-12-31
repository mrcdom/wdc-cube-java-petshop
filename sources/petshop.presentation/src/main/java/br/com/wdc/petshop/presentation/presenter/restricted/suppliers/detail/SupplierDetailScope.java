package br.com.wdc.petshop.presentation.presenter.restricted.suppliers.detail;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.EventOf3;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.MarkedField;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.supplier.SupplierStructs.PurchaseOrderStatus;
import br.com.wdc.petshop.i18n.Message;

/**
 * A supplier's record ({@link SupplierDetailPresenter}): the registration (the name, the CNPJ, the lead time, the
 * contacts) and the supplier's purchase orders. The registration's fields come back as they are typed (live form
 * fields, framework ADR 0126); a contact's field, when it is left.
 */
public class SupplierDetailScope extends Scope {

    public static final String CLASS_ID = "4bc3644a7972";

    /** The supplier; {@code null}: a new one. */
    public final Prop<Long> supplier = prop("supplier");

    /** The name the record is under: the one saved. */
    public final Prop<String> title = prop("title", "");

    public final MarkedField<String, Message> name = markedLiveField(1, FormParam.asString("name"), "");

    /** Digits only (the field has a mask). */
    public final MarkedField<String, Message> cnpj = markedLiveField(2, FormParam.asString("cnpj"), "");

    /** The lead time, in days, as typed. */
    public final MarkedField<String, Message> leadDays = markedLiveField(3, FormParam.asString("leadDays"), "");

    public final Prop<List<ContactLine>> contacts = prop("contacts", List.of());

    /** How many products it supplies. */
    public final Prop<Integer> productCount = prop("productCount", 0);

    /** Its purchase orders, the most recent first. */
    public final Prop<List<OrderLine>> orders = prop("orders", List.of());

    public final Prop<Boolean> ordersLoading = prop("ordersLoading", false);

    public final Prop<Boolean> loading = prop("loading", false);

    public final Prop<Boolean> saving = prop("saving", false);

    /** Changed since it was shown or saved. */
    public final Prop<Boolean> dirty = prop("dirty", false);

    /** May be saved: changed, or new. */
    public final Prop<Boolean> canSave = prop("canSave", false);

    /** May be deleted: no products, no orders. */
    public final Prop<Boolean> canDelete = prop("canDelete", false);

    /** What is wrong with the contacts (a field's mark goes beside it); {@code null}: nothing. */
    public final Prop<Message> contactsError = prop("contactsError");

    /** The result of the last save or deletion, or why it was refused; kept by a failed navigation. */
    public final Prop<Message> notice = keptProp("notice", null);

    /** Why the supplier did not come; the view offers to try again. */
    public final ErrorProp<Message> error = errorProp("error");

    /**
     * A contact's field left: the contact's key, the field ({@code name}, {@code phone} or {@code email}), the text.
     */
    public final EventOf3<String, String, String> onEditContact = eventOf3(4, FormParam.asString("p.key"), FormParam
            .asString("p.field"), FormParam.asString("p.value"));

    public final Event onAddContact = event(5);

    /** Removes a contact, by its key. */
    public final EventOf<String> onRemoveContact = eventOf(6, FormParam.asString("p.key"));

    public final Event onSave = event(7);

    /** Gives the changes up: the supplier as saved. */
    public final Event onDiscard = event(8);

    public final Event onDelete = event(9);

    /** Back to the list. */
    public final Event onBack = event(10);

    /** Opens a purchase order, by its id. */
    public final EventOf<Long> onOpenOrder = eventOf(11, FormParam.asLong("p.orderId"));

    public final Event onNewOrder = event(12);

    public final Event onRetry = event(13);

    /** A contact, as the record edits it. */
    public static final class ContactLine {

        /** Who it is in the record (a new one has none in the actions). */
        public String key;

        public String name;

        /** Digits only. */
        public String phone;

        public String email;

        public ContactLine() {
        }

        public ContactLine(String key, String name, String phone, String email) {
            this.key = key;
            this.name = name;
            this.phone = phone;
            this.email = email;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof ContactLine that && Objects.equals(this.key, that.key) && Objects.equals(
                    this.name, that.name) && Objects.equals(this.phone, that.phone)
                    && Objects.equals(this.email,
                            that.email);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.key, this.name, this.phone, this.email);
        }
    }

    /** A purchase order of the supplier. */
    public static final class OrderLine {

        public Long id;

        /** When it was made, {@code YYYY-MM-DDTHH:MM}. */
        public String createdAt;

        /** DRAFT, SENT or RECEIVED. */
        public PurchaseOrderStatus status;

        /** The sum of its items' quantities. */
        public Integer units;

        /** In cents. */
        public Integer total;

        public OrderLine() {
        }

        public OrderLine(Long id, String createdAt, PurchaseOrderStatus status, Integer units, Integer total) {
            this.id = id;
            this.createdAt = createdAt;
            this.status = status;
            this.units = units;
            this.total = total;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof OrderLine that && Objects.equals(this.id, that.id) && Objects.equals(
                    this.createdAt, that.createdAt) && Objects.equals(this.status, that.status)
                    && Objects.equals(
                            this.units, that.units)
                    && Objects.equals(this.total, that.total);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.createdAt, this.status, this.units, this.total);
        }
    }
}

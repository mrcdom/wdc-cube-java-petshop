package br.com.wdc.petshop.presentation.presenter.restricted.suppliers.detail;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.FormChecks;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.api.BrDocuments;
import br.com.wdc.petshop.api.supplier.PurchaseOrderQuery;
import br.com.wdc.petshop.api.supplier.SupplierCreate;
import br.com.wdc.petshop.api.supplier.SupplierDelete;
import br.com.wdc.petshop.api.supplier.SupplierGet;
import br.com.wdc.petshop.api.supplier.SupplierStructs;
import br.com.wdc.petshop.api.supplier.SupplierStructs.Contact;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderItemRow;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderRow;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierFields;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierRow;
import br.com.wdc.petshop.api.supplier.SupplierUpdate;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.i18n.TypedNumbers;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.TypedText;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.detail.SupplierDetailScope.ContactLine;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.detail.SupplierDetailScope.OrderLine;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.detail.order.SupplierOrderKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.list.SupplierListKeys;

/**
 * A supplier's record: the registration (a new supplier's, or the changes and the deletion of one) and its purchase
 * orders, whose dialog tells the record when it saved one ({@link #refreshOrders}). What is wrong with a field is
 * marked at once; what is missing, once the user tried to save. The server checks it all again.
 */
public class SupplierDetailPresenter extends AbstractCubePresenter<PetshopApplication, SupplierDetailScope> {

    /** A new supplier's lead time. */
    static final String DEFAULT_LEAD_DAYS = "7";

    /** The record at hand (or on its way): {@code new}, or the supplier's id; {@code null} after a failure. */
    private final Prop<String> loadedFor = state("loadedFor");

    /** The registration as shown or saved: what the record compares with, and gives back on Discard. */
    private final Prop<Form> loaded = state("loaded");

    /** The fields' checks: a wrong value marked at once, a required one once the user tried to save. */
    private final FormChecks<Message> form;

    private int nextKey = 1;

    private final Delivery<SupplierRow> load = this.<SupplierRow>delivery(this::loaded, this::loadFailed);

    private final Delivery<List<OrderRow>> orders = this.<List<OrderRow>>delivery(this::ordersLoaded,
            this::ordersFailed)
            .complementary();

    /** What the form holds. */
    private record Form(String name, String cnpj, String leadDays, List<ContactLine> contacts) {

        /** The same, a contact's key aside. */
        boolean sameAs(Form other) {
            return other != null && this.name.equals(other.name) && this.cnpj.equals(other.cnpj) && this.leadDays
                    .equals(other.leadDays) && contactsOf(this.contacts).equals(contactsOf(other.contacts));
        }

        private static List<List<String>> contactsOf(List<ContactLine> contacts) {
            return contacts.stream()
                    .map(contact -> List.of(contact.name, contact.phone, contact.email))
                    .toList();
        }
    }

    public SupplierDetailPresenter(PetshopApplication app) {
        super(app, new SupplierDetailScope());
        this.form = checksOf(this.scope);
        var s = this.scope;
        s.name.onInput(this::onName);
        s.cnpj.onInput(this::onCnpj);
        s.leadDays.onInput(this::onLeadDays);
        s.onEditContact.bind(this::onEditContact);
        s.onAddContact.bind(this::onAddContact);
        s.onRemoveContact.bind(this::onRemoveContact);
        s.onSave.bind(this::onSave);
        s.onDiscard.bind(this::onDiscard);
        s.onDelete.bind(this::onDelete);
        s.onBack.bind(this::onBack);
        s.onOpenOrder.bind(this::onOpenOrder);
        s.onNewOrder.bind(this::onNewOrder);
        s.onRetry.bind(this::onRetry);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new SupplierDetailKeys(this.app, intent);
        var supplierId = keys.supplier();
        this.scope.supplier.set(supplierId);
        // opening and closing an order passes through here: the registration at hand stays
        if (!Objects.equals(markOf(supplierId), this.loadedFor.get())) {
            open(supplierId);
        }
        keys.showInParent(this.scope);
        if (!deepest) {
            keys.withDetail(this);
        }
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new SupplierDetailKeys(this.app, intent).withSupplier(this.scope.supplier.get());
    }

    /** The order dialog saved an order: the orders are read again. */
    public void refreshOrders() {
        var supplierId = this.scope.supplier.get();
        if (supplierId != null) {
            loadOrders(supplierId);
        }
    }

    /** The supplier's name, for the order dialog's title; empty until it comes. */
    public String supplierName() {
        return this.scope.title.get();
    }

    // :: What the user types

    private void onName(String typed) {
        typed(this.scope.name, TypedText.cut(typed, 80));
    }

    private void onCnpj(String typed) {
        typed(this.scope.cnpj, BrDocuments.cnpj(typed));
    }

    private void onLeadDays(String typed) {
        typed(this.scope.leadDays, TypedText.cut(typed == null ? "" : typed.trim(), 3));
    }

    /** A contact's field: the phone in digits, the others trimmed and cut. */
    private void onEditContact(String key, String field, String value) {
        var clean = switch (field == null ? "" : field) {
        case "name" -> TypedText.cut(value == null ? "" : value.trim(), 60);
        case "phone" -> BrDocuments.phone(value);
        case "email" -> TypedText.cut(value == null ? "" : value.trim(), 120);
        default -> null;
        };
        if (clean == null) {
            return;
        }
        this.scope.contacts.set(this.scope.contacts.get()
                .stream()
                .map(contact -> Objects.equals(contact.key, key) ? edited(contact, field, clean) : contact)
                .toList());
        changed();
    }

    private void onAddContact() {
        var contacts = new ArrayList<>(this.scope.contacts.get());
        contacts.add(new ContactLine("n" + this.nextKey++, "", "", ""));
        this.scope.contacts.set(List.copyOf(contacts));
        changed();
    }

    private void onRemoveContact(String key) {
        this.scope.contacts.set(this.scope.contacts.get()
                .stream()
                .filter(contact -> !Objects.equals(contact.key, key))
                .toList());
        changed();
    }

    // :: Saving

    /** The registration saved: a new supplier's record becomes the supplier's, in place of the empty one. */
    private void onSave() {
        var s = this.scope;
        var fieldsOk = this.form.submit();
        if (!fieldsOk || contactsError() != null) {
            s.notice.set(Messages.suppliersDetailCheckFields());
            return;
        }
        var fields = new SupplierFields(s.name.get()
                .trim(), s.cnpj.get(),
                s.contacts.get()
                        .stream()
                        .map(contact -> new Contact(contact.name.trim(), contact.phone, contact.email))
                        .toList(),
                Integer.valueOf(s.leadDays.get()
                        .trim()));
        var supplierId = s.supplier.get();
        s.notice.set(null);
        SupplierRow saved;
        try {
            saved = supplierId == null ? this.app.actions()
                    .run(new SupplierCreate().withFields(fields))
                    .supplier()
                    : this.app.actions()
                            .run(new SupplierUpdate()
                                    .withSupplierId(supplierId)
                                    .withFields(fields))
                            .supplier();
        } catch (ApiException refused) {
            if (ApiErrorMessages.isTheRequests(refused)) {
                s.notice.set(ApiErrorMessages.of(refused));
                return;
            }
            throw refused;
        }
        if (supplierId == null) {
            // the record now has an id: written over the entry, so Back skips the empty form
            this.app.replaceHistoryEntry();
            s.supplier.set(saved.id());
            this.loadedFor.set(markOf(saved.id()));
            loadOrders(saved.id());
        }
        showSupplier(saved);
        s.notice.set(supplierId == null ? Messages.suppliersDetailCreated() : Messages.suppliersDetailSaved());
    }

    private void onDiscard() {
        if (this.loaded.get() != null) {
            showForm(this.loaded.get());
        }
        this.form.reset();
        this.scope.notice.set(null);
    }

    /** The record is gone: the list in place of its entries (framework ADR 0114), so Back does not return to it. */
    private void onDelete() {
        var supplierId = this.scope.supplier.get();
        if (supplierId == null || !Boolean.TRUE.equals(this.scope.canDelete.get())) {
            return;
        }
        try {
            this.app.actions()
                    .run(new SupplierDelete().withSupplierId(supplierId));
        } catch (ApiException refused) {
            if (ApiErrorMessages.isTheRequests(refused)) {
                this.scope.notice.set(ApiErrorMessages.of(refused));
                return;
            }
            throw refused;
        }
        new SupplierListKeys(this.app).flipReplacing(SupplierDetailKeys.PLACE);
    }

    /** In place of the record, as Back would. */
    private void onBack() {
        new SupplierListKeys(this.app).flipReplacing();
    }

    private void onOpenOrder(Long orderId) {
        if (orderId != null && this.scope.supplier.get() != null) {
            new SupplierOrderKeys(this.app).withOrder(orderId)
                    .flip();
        }
    }

    private void onNewOrder() {
        if (this.scope.supplier.get() != null) {
            new SupplierOrderKeys(this.app).withOrder(null)
                    .flip();
        }
    }

    private void onRetry() {
        open(this.scope.supplier.get());
    }

    // :: Loading

    private void open(Long supplierId) {
        var s = this.scope;
        this.loadedFor.set(markOf(supplierId));
        this.form.reset();
        s.error.clear();
        s.notice.set(null);
        if (supplierId == null) {
            s.loading.set(false);
            s.title.set("");
            s.productCount.set(0);
            s.orders.set(List.of());
            this.loaded.set(new Form("", "", DEFAULT_LEAD_DAYS, List.of()));
            showForm(this.loaded.get());
            return;
        }
        s.loading.set(true);
        this.load.start(() -> this.app.actions()
                .run(new SupplierGet().withSupplierId(supplierId))
                .supplier());
        loadOrders(supplierId);
    }

    private void loaded(SupplierRow row) {
        if (!Objects.equals(row.id(), this.scope.supplier.get())) {
            return;
        }
        this.scope.loading.set(false);
        showSupplier(row);
    }

    private void loadFailed(Exception caught) {
        this.loadedFor.set(null);
        this.scope.loading.set(false);
        if (caught instanceof ApiException failure && (failure.is(SupplierStructs.Error.SUPPLIER_NOT_FOUND) || failure
                .is(Api.Error.NOT_FOUND))) {
            this.scope.error.set(1, Messages.suppliersDetailNotFound(this.scope.supplier.get()));
        } else {
            this.scope.error.set(2, Messages.suppliersDetailOpenFailed());
        }
    }

    private void loadOrders(long supplierId) {
        this.scope.ordersLoading.set(true);
        this.orders.start(() -> this.app.actions()
                .run(new PurchaseOrderQuery().withSupplierId(supplierId))
                .orders());
    }

    private void ordersLoaded(List<OrderRow> orders) {
        this.scope.ordersLoading.set(false);
        this.scope.orders.set(orders.stream()
                .filter(order -> Objects.equals(order.supplierId(), this.scope.supplier.get()))
                .map(order -> new OrderLine(order.id(), order.createdAt(), order.status(), order.items()
                        .stream()
                        .mapToInt(OrderItemRow::quantity)
                        .sum(), order.total()))
                .toList());
        enable();
    }

    private void ordersFailed(Exception caught) {
        this.scope.ordersLoading.set(false);
        this.scope.notice.set(Messages.suppliersDetailOrdersFailed());
    }

    private void showSupplier(SupplierRow row) {
        this.scope.title.set(row.name());
        this.scope.productCount.set(row.productCount());
        this.loaded.set(new Form(row.name(), row.cnpj(), String.valueOf(row.leadDays()), row.contacts()
                .stream()
                .map(contact -> new ContactLine("c" + this.nextKey++, contact.name(), contact.phone(), contact
                        .email()))
                .toList()));
        showForm(this.loaded.get());
    }

    private void showForm(Form form) {
        var s = this.scope;
        s.name.set(form.name());
        s.cnpj.set(form.cnpj());
        s.leadDays.set(form.leadDays());
        s.contacts.set(form.contacts());
        s.dirty.set(false);
        this.form.check();
        s.contactsError.set(contactsError());
        enable();
    }

    // :: What is wrong

    private Form form() {
        var s = this.scope;
        return new Form(s.name.get(), s.cnpj.get(), s.leadDays.get(), s.contacts.get());
    }

    /** The user changed {@code field}, kept as {@code kept}: it goes back only when it had to be cut or cleaned. */
    private void typed(br.com.wdc.framework.cube.Prop<String> field, String kept) {
        field.set(kept);
        changed();
    }

    /** Changed against what came (typing it back is no change); the contacts marked; the save enabled. */
    private void changed() {
        this.scope.dirty.set(!form().sameAs(this.loaded.get()));
        this.scope.contactsError.set(contactsError());
        enable();
    }

    private void enable() {
        var s = this.scope;
        var isNew = s.supplier.get() == null;
        s.canSave.set(!s.saving.get() && !s.loading.get() && (s.dirty.get() || isNew));
        s.canDelete.set(!isNew && s.productCount.get() == 0 && s.orders.get()
                .isEmpty() && !s.ordersLoading.get());
    }

    /** The checks of the name (once submitted), the CNPJ and the lead time (at once when whole, all once submitted). */
    private FormChecks<Message> checksOf(SupplierDetailScope s) {
        return this.<Message>formChecks()
                .onSubmit(s.name, name -> name.isBlank() ? Messages.suppliersDetailNameRequired()
                        : null)
                .atOnce(s.cnpj, cnpj -> cnpj.length() == BrDocuments.CNPJ_LENGTH ? cnpjError(cnpj) : null)
                .onSubmit(s.cnpj, SupplierDetailPresenter::cnpjError)
                .atOnce(s.leadDays, lead -> lead.isBlank() ? null : leadError(lead))
                .onSubmit(s.leadDays, SupplierDetailPresenter::leadError);
    }

    private static Message cnpjError(String cnpj) {
        return BrDocuments.validCnpj(cnpj) ? null : Messages.suppliersDetailCnpjInvalid();
    }

    private static Message leadError(String lead) {
        return TypedNumbers.whole(lead, 0, 120) != null ? null : Messages.suppliersDetailLeadRange();
    }

    /** A contact without a name, or with an e-mail out of its form. */
    private Message contactsError() {
        var contacts = this.scope.contacts.get();
        if (contacts.stream()
                .anyMatch(contact -> contact.name.isBlank())) {
            return Messages.suppliersDetailContactNameRequired();
        }
        return contacts.stream()
                .anyMatch(contact -> !contact.email.isBlank() && !BrDocuments.validEmail(contact.email))
                        ? Messages.suppliersDetailContactEmailInvalid()
                        : null;
    }

    private static String markOf(Long supplierId) {
        return supplierId == null ? "new" : supplierId.toString();
    }

    /** The contact with {@code field} (name, phone or e-mail) now {@code value}. */
    private static ContactLine edited(ContactLine contact, String field, String value) {
        return switch (field) {
        case "name" -> new ContactLine(contact.key, value, contact.phone, contact.email);
        case "phone" -> new ContactLine(contact.key, contact.name, value, contact.email);
        default -> new ContactLine(contact.key, contact.name, contact.phone, value);
        };
    }
}

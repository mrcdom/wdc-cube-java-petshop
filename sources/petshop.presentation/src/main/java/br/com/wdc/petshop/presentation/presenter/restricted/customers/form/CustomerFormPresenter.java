package br.com.wdc.petshop.presentation.presenter.restricted.customers.form;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractPresenter;
import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.api.customer.CustomerGet;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerFields;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.api.profile.ProfileQuery.UnitSummary;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.component.address.AddressFormPresenter;
import br.com.wdc.petshop.presentation.component.address.AddressFormPresenter.AddressValue;
import br.com.wdc.petshop.presentation.component.customerpicker.CustomerPickerPresenter;
import br.com.wdc.petshop.presentation.component.customerpicker.CustomerPickerScope.CustomerOption;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.form.CustomerFormScope.UnitChoice;

/**
 * The customer form, used in two places (the new registration and the record's Data tab): what the user types, the
 * address and referral components it owns, the marks of what is wrong, and reading what to save. It has no place:
 * its owner decides when to show it, save it and leave; the form tells it whether it may.
 */
public class CustomerFormPresenter
        extends ChildPresenter<PetshopApplication, AbstractPresenter<PetshopApplication, ?>, CustomerFormScope> {

    /** The errors of a save that belong to the form: the field's or the CPF taken. */
    private static final List<String> FORM_ERRORS = List.of(CustomerStructs.Error.INVALID_NAME,
            CustomerStructs.Error.INVALID_CPF, CustomerStructs.Error.CPF_TAKEN, CustomerStructs.Error.PHONE_REQUIRED,
            CustomerStructs.Error.INVALID_PHONE, CustomerStructs.Error.INVALID_EMAIL, CustomerStructs.Error.INVALID_CEP,
            CustomerStructs.Error.REFERRER_MISSING, CustomerStructs.Error.UNIT_MISSING)
            .stream()
            .map(CustomerStructs.Error::code)
            .toList();

    public final AddressFormPresenter address;

    public final CustomerPickerPresenter referrer;

    /** The customer shown: the referral does not offer them. */
    private Long customerId;

    private Long referredBy;

    /** The owner tried to save: the empty required fields are marked. */
    private boolean submitted;

    private final Delivery<CustomerRow> referrerLabel = this.<CustomerRow>delivery(this::referrerFound)
            .complementary();

    public CustomerFormPresenter(AbstractPresenter<PetshopApplication, ?> owner) {
        super(owner, new CustomerFormScope());
        // the address is the draft's too: a change marks the form
        this.address = new AddressFormPresenter(this, () -> this.scope.dirty.set(true));
        this.referrer = new CustomerPickerPresenter(this, new CustomerPickerPresenter.Handlers(this::pickReferrer,
                () -> pickReferrer(null), () -> this.customerId));
        this.referrer.scope.caption.set(Messages.customersFormReferredBy());
        this.referrer.scope.placeholder.set(Messages.customersFormReferrerEmpty());
        this.scope.address.set(this.address.scope);
        this.scope.referrer.set(this.referrer.scope);
        this.scope.name.onInput(this::onName);
        this.scope.cpf.onInput(this::onCpf);
        this.scope.phone.onInput(this::onPhone);
        this.scope.phone2.onInput(this::onPhone2);
        this.scope.email.onInput(this::onEmail);
        this.scope.marketing.onInput(this::onMarketing);
        this.scope.unitId.onInput(this::onUnitId);
    }

    /** Shows a customer, or the empty form at {@code unitId}; the units to choose are the user's. */
    public void show(CustomerRow row, Long unitId) {
        var s = this.scope;
        this.customerId = row == null ? null : row.id();
        var profile = this.app.getProfile();
        s.units.set(profile == null ? List.of() : profile.units()
                .stream()
                .map(CustomerFormPresenter::choiceOf)
                .toList());
        s.name.set(row == null ? "" : row.name());
        s.cpf.set(row == null ? "" : row.cpf());
        s.phone.set(row == null || row.phones()
                .isEmpty() ? ""
                        : row.phones()
                                .get(0));
        s.phone2.set(row == null || row.phones()
                .size() < 2 ? ""
                        : row.phones()
                                .get(1));
        s.email.set(row == null ? "" : row.email());
        s.marketing.set(row != null && Boolean.TRUE.equals(row.marketing()));
        s.unitId.set(row != null ? row.unitId() : unitId);
        s.dirty.set(false);
        s.error.clear();
        this.submitted = false;
        mark();
        this.address.show(new AddressValue(row == null ? "" : row.cep(), row == null ? "" : row.address()));
        this.referredBy = row == null ? null : row.referredBy();
        this.referrer.show(null);
        // what is missing for showing (the CEP's city, the referrer's name) comes after, with no wait
        this.address.complete();
        if (this.referredBy != null) {
            var id = this.referredBy;
            this.referrerLabel.start(() -> this.app.actions()
                    .run(new CustomerGet().withCustomerId(id))
                    .customer());
        }
    }

    /** Shown, with no way to change it. */
    public void setReadOnly(boolean readOnly) {
        this.scope.readOnly.set(readOnly);
        this.address.setReadOnly(readOnly);
        this.referrer.setReadOnly(readOnly);
    }

    /** The owner tries to save: marks what is wrong; answers whether it may. */
    public boolean submit() {
        this.submitted = true;
        mark();
        var addressOk = this.address.submit();
        return valid() && addressOk;
    }

    /** What to save. */
    public CustomerFields read() {
        var s = this.scope;
        var address = this.address.read();
        var phones = new ArrayList<String>();
        for (var phone : List.of(s.phone.get(), s.phone2.get())) {
            if (!phone.isEmpty()) {
                phones.add(phone);
            }
        }
        return new CustomerFields(s.name.get()
                .trim(), s.cpf.get(), List.copyOf(phones),
                s.email.get()
                        .trim(),
                address.cep(), address.address(), this.referredBy, s.marketing.get(), s.unitId.get());
    }

    /**
     * What a refused save means: an error of the form's (a field's, the CPF taken) shows in the form, and answers
     * {@code true}; any other is not the form's.
     */
    public boolean refused(ApiException failure) {
        if (!FORM_ERRORS.contains(failure.code())) {
            return false;
        }
        this.scope.error.set(1, ApiErrorMessages.of(failure));
        return true;
    }

    // :: What the user types

    private void onName(String typed) {
        typed(this.scope.name, cut(typed, 80));
    }

    private void onCpf(String typed) {
        typed(this.scope.cpf, cut(digits(typed), 11));
    }

    private void onPhone(String typed) {
        typed(this.scope.phone, phoneDigits(typed));
    }

    private void onPhone2(String typed) {
        typed(this.scope.phone2, phoneDigits(typed));
    }

    private void onEmail(String typed) {
        typed(this.scope.email, cut(typed == null ? "" : typed.trim(), 120));
    }

    private void onMarketing(Boolean marketing) {
        edited();
    }

    /** A unit not among the user's is ignored. */
    private void onUnitId(Long unitId) {
        if (this.scope.units.get()
                .stream()
                .anyMatch(unit -> Objects.equals(unit.id, unitId))) {
            edited();
        } else {
            // a unit the form does not offer: none, which the save refuses
            this.scope.unitId.set(null);
        }
    }

    /** The user changed {@code field}, kept as {@code kept}: it goes back only when it had to be cut or cleaned. */
    private void typed(Prop<String> field, String kept) {
        field.set(kept);
        edited();
    }

    /** The user changed a field: the draft differs from what came (a reaction runs only on a change). */
    private void edited() {
        this.scope.dirty.set(true);
        mark();
    }

    private void pickReferrer(Long id) {
        this.referredBy = id;
        this.scope.dirty.set(true);
    }

    private void referrerFound(CustomerRow row) {
        if (Objects.equals(row.id(), this.referredBy)) {
            this.referrer.show(new CustomerOption(row.id(), row.name(), row.cpf(), row.phones()
                    .isEmpty() ? ""
                            : row.phones()
                                    .get(0)));
        }
    }

    // :: What is wrong

    /** The form, the address aside, may be saved. */
    public boolean valid() {
        return errors(true).stream()
                .allMatch(Objects::isNull);
    }

    /** The marks: what is wrong at once, the required fields missing once the owner tried to save. */
    private void mark() {
        var errors = errors(this.submitted);
        this.scope.nameError.set(errors.get(0));
        this.scope.cpfError.set(errors.get(1));
        this.scope.phoneError.set(errors.get(2));
        this.scope.phone2Error.set(errors.get(3));
        this.scope.emailError.set(errors.get(4));
    }

    /** Each field's mark: the name's, the CPF's, the phone's, the other phone's, the e-mail's. */
    private List<Message> errors(boolean strict) {
        var s = this.scope;
        var name = s.name.get()
                .trim();
        var cpf = s.cpf.get();
        var phone = s.phone.get();
        var phone2 = s.phone2.get();
        var email = s.email.get()
                .trim();
        var out = new ArrayList<Message>();
        out.add(name.isEmpty() ? (strict ? Messages.customersFormNameRequired() : null)
                : name.length() < 3 ? Messages.customersFormNameShort() : null);
        out.add(cpf.isEmpty() ? (strict ? Messages.customersFormCpfRequired() : null)
                : cpf.length() < 11 ? (strict ? Messages.customersFormCpfLength() : null)
                        : validCpf(cpf) ? null : Messages.customersFormCpfInvalid());
        out.add(phone.isEmpty() ? (strict ? Messages.customersFormPhoneRequired() : null)
                : validPhone(phone) || !strict ? null : Messages.customersFormPhoneInvalid());
        out.add(phone2.isEmpty() || validPhone(phone2) || !strict ? null : Messages.customersFormPhoneInvalid());
        out.add(email.isEmpty() || email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") ? null
                : Messages.customersFormEmailInvalid());
        return out;
    }

    // :: The rules of a registration (the server checks them again)

    private static String digits(String text) {
        return text == null ? "" : text.replaceAll("\\D", "");
    }

    private static String cut(String text, int max) {
        var value = text == null ? "" : text;
        return value.length() > max ? value.substring(0, max) : value;
    }

    /** A phone's digits, without the country's code ({@code +55}), at most 11. */
    static String phoneDigits(String text) {
        var digits = digits(text);
        if (digits.length() > 11 && digits.startsWith("55")) {
            digits = digits.substring(2);
        }
        return cut(digits, 11);
    }

    static boolean validPhone(String phone) {
        return phone.length() == 10 || phone.length() == 11;
    }

    /** A CPF with its two check digits right: 11 digits, not all the same. */
    static boolean validCpf(String cpf) {
        if (cpf.length() != 11 || cpf.matches("(\\d)\\1{10}")) {
            return false;
        }
        for (var length = 9; length <= 10; length++) {
            var sum = 0;
            for (var i = 0; i < length; i++) {
                sum += (cpf.charAt(i) - '0') * (length + 1 - i);
            }
            var rest = (sum * 10) % 11;
            if ((rest == 10 ? 0 : rest) != cpf.charAt(length) - '0') {
                return false;
            }
        }
        return true;
    }

    private static UnitChoice choiceOf(UnitSummary unit) {
        return new UnitChoice(unit.id(), unit.name(), unit.state());
    }
}

package br.com.wdc.petshop.presentation.presenter.restricted.customers.form;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractPresenter;
import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.FormChecks;
import br.com.wdc.petshop.api.BrDocuments;
import br.com.wdc.petshop.api.customer.CustomerGet;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerFields;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.api.profile.ProfileQuery.UnitSummary;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.TypedText;
import br.com.wdc.petshop.presentation.component.address.AddressFormPresenter;
import br.com.wdc.petshop.presentation.component.address.AddressFormPresenter.AddressValue;
import br.com.wdc.petshop.presentation.component.customerpicker.CustomerPickerPresenter;
import br.com.wdc.petshop.presentation.component.customerpicker.CustomerPickerScope.CustomerOption;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.form.CustomerFormScope.UnitChoice;

/**
 * The customer form, used in two places (the new registration and the record's Data tab): what the user types, the
 * address and referral components it owns, the marks of what is wrong, and reading what to save. It has no place: its
 * owner decides when to show it, save it and leave; the form tells it whether it may.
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

    /** The form's checks: a wrong value marked at once, a required one left empty once the owner tried to save. */
    private final FormChecks<Message> form;

    private final Delivery<CustomerRow> referrerLabel = this.<CustomerRow>delivery(this::referrerFound)
            .complementary();

    public CustomerFormPresenter(AbstractPresenter<PetshopApplication, ?> owner) {
        super(owner, new CustomerFormScope());
        // the address is the draft's too: a change marks the form
        this.form = checksOf(this.scope);
        this.address = new AddressFormPresenter(this, this.form::markChanged);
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
        this.scope.unitId.onInput(this::onUnitId);
    }

    /** Shows a customer, or the empty form at {@code unitId}; the units to choose are the user's. */
    public void show(CustomerRow row, Long unitId) {
        var s = this.scope;
        this.customerId = row == null ? null : row.id();
        var profile = this.app.getProfile();
        s.units.set(profile == null ? List.of()
                : profile.units()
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
        s.error.clear();
        this.form.reset();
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
        var formOk = this.form.submit();
        var addressOk = this.address.submit();
        return formOk && addressOk;
    }

    /** Saved: what it shows is the record now, unchanged. */
    public void saved() {
        this.form.reset();
    }

    /** What to save. */
    public CustomerFields read() {
        var s = this.scope;
        var typedAddress = this.address.read();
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
                typedAddress.cep(), typedAddress.address(), this.referredBy, s.marketing.get(), s.unitId.get());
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

    // each reaction keeps what the field takes; the form's checks run after it (framework ADR 0132)

    private void onName(String typed) {
        this.scope.name.set(TypedText.cut(typed, 80));
    }

    private void onCpf(String typed) {
        this.scope.cpf.set(BrDocuments.cpf(typed));
    }

    private void onPhone(String typed) {
        this.scope.phone.set(BrDocuments.phone(typed));
    }

    private void onPhone2(String typed) {
        this.scope.phone2.set(BrDocuments.phone(typed));
    }

    private void onEmail(String typed) {
        this.scope.email.set(TypedText.cut(typed == null ? "" : typed.trim(), 120));
    }

    /** A unit not among the user's is none, which the save refuses. */
    private void onUnitId(Long unitId) {
        if (this.scope.units.get()
                .stream()
                .noneMatch(unit -> Objects.equals(unit.id, unitId))) {
            this.scope.unitId.set(null);
        }
    }

    private void pickReferrer(Long id) {
        this.referredBy = id;
        this.form.markChanged();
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
        return this.form.valid();
    }

    /** The checks of each field: the name's, the CPF's, the phones', the e-mail's (the server checks them again). */
    private static FormChecks<Message> checksOf(CustomerFormScope s) {
        return new FormChecks<Message>(s).onSubmit(s.name, name -> name.isBlank() ? Messages.customersFormNameRequired()
                : null)
                .atOnce(s.name, CustomerFormPresenter::nameError)
                .onSubmit(s.cpf, cpf -> cpf.isEmpty() ? Messages.customersFormCpfRequired() : null)
                .onSubmit(s.cpf, CustomerFormPresenter::cpfLengthError)
                .atOnce(s.cpf, CustomerFormPresenter::cpfError)
                .onSubmit(s.phone, phone -> phone.isEmpty() ? Messages.customersFormPhoneRequired() : null)
                .onSubmit(s.phone, CustomerFormPresenter::phoneError)
                .onSubmit(s.phone2, CustomerFormPresenter::phoneError)
                .atOnce(s.email, CustomerFormPresenter::emailError)
                .tracks(s.marketing, s.unitId)
                .changedIn(s.dirty);
    }

    /** A name typed too short. */
    private static Message nameError(String name) {
        return !name.isBlank() && name.strip()
                .length() < 3 ? Messages.customersFormNameShort() : null;
    }

    /** A CPF begun and not finished. */
    private static Message cpfLengthError(String cpf) {
        return !cpf.isEmpty() && cpf.length() < BrDocuments.CPF_LENGTH ? Messages.customersFormCpfLength() : null;
    }

    /** A whole CPF whose check digits are wrong. */
    private static Message cpfError(String cpf) {
        return cpf.length() == BrDocuments.CPF_LENGTH && !BrDocuments.validCpf(cpf) ? Messages.customersFormCpfInvalid()
                : null;
    }

    /** An e-mail given and not valid. */
    private static Message emailError(String email) {
        return email.isBlank() || BrDocuments.validEmail(email.strip()) ? null : Messages.customersFormEmailInvalid();
    }

    private static Message phoneError(String phone) {
        return phone.isEmpty() || BrDocuments.validPhone(phone) ? null : Messages.customersFormPhoneInvalid();
    }

    // :: The units

    private static UnitChoice choiceOf(UnitSummary unit) {
        return new UnitChoice(unit.id(), unit.name(), unit.state());
    }
}

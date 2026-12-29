package br.com.wdc.petshop.presentation.component.address;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractPresenter;
import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.FormChecks;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.api.BrDocuments;
import br.com.wdc.petshop.api.customer.CepGet;
import br.com.wdc.petshop.api.customer.CepGet.CepAddress;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.TypedText;

/**
 * The address form. The address is its owner's state: the owner shows it here ({@link #show}) and reads it when it
 * saves ({@link #read}); it is told when what it would save changed ({@code onChange}: what the user typed, or the
 * street and district a lookup filled in), to mark its draft. A complete CEP looks its address up ({@link CepGet}), off
 * the turn ({@link Delivery}): the last one asked wins, and showing another address drops what was on its way.
 */
public class AddressFormPresenter
        extends ChildPresenter<PetshopApplication, AbstractPresenter<PetshopApplication, ?>, AddressFormScope> {

    /**
     * The address as the registration keeps it.
     *
     * @param cep     digits only; empty without one
     * @param address the address line ({@link AddressLine})
     */
    public record AddressValue(String cep, String address) {
    }

    /** A lookup's answer: the address, or {@code null} for a CEP unknown; with whether it fills in the street. */
    private record Looked(CepAddress address, boolean fill) {
    }

    private final Runnable onChange;

    private final Delivery<Looked> lookup = this.<Looked>delivery(this::looked, this::lookupFailed)
            .complementary();

    /** The address's checks: the CEP's at once, the required fields once the owner tried to save. */
    private final FormChecks<Message> form;

    /**
     * The CEP's digits the form kept last: what the user typed is the field's before its reaction runs, so a change of
     * the digits is told against these.
     */
    private String lastCep = "";

    /** The CEP the lookup could not find. */
    private boolean cepUnknown;

    public AddressFormPresenter(AbstractPresenter<PetshopApplication, ?> owner) {
        this(owner, () -> {
        });
    }

    /** @param onChange told when what {@link #read} gives changed by the user's hand; the owner marks its draft */
    public AddressFormPresenter(AbstractPresenter<PetshopApplication, ?> owner, Runnable onChange) {
        super(owner, new AddressFormScope());
        this.onChange = onChange;
        this.form = checksOf(this.scope);
        this.scope.cep.onInput(this::onCep);
        this.scope.street.onInput(this::onStreet);
        this.scope.number.onInput(this::onNumber);
        this.scope.complement.onInput(this::onComplement);
        this.scope.district.onInput(this::onDistrict);
        this.scope.onLookup.bind(this::onLookup);
    }

    /** Shows the stored address; a lookup on its way is dropped. The city and state come by {@link #complete}. */
    public void show(AddressValue value) {
        this.lookup.cancel();
        var parts = AddressLine.parse(value == null ? "" : value.address());
        this.lastCep = value == null || value.cep() == null ? "" : value.cep();
        this.scope.cep.set(this.lastCep);
        this.scope.street.set(parts.street());
        this.scope.number.set(parts.number());
        this.scope.complement.set(parts.complement());
        this.scope.district.set(parts.district());
        this.scope.city.set("");
        this.scope.state.set("");
        this.scope.looking.set(false);
        this.cepUnknown = false;
        this.form.reset();
    }

    /** Fills in the city and state of the CEP shown, leaving what was typed as it is. */
    public void complete() {
        if (BrDocuments.validCep(this.scope.cep.get()) && this.scope.city.get()
                .isEmpty()) {
            startLookup(false);
        }
    }

    /** The address to save. */
    public AddressValue read() {
        var line = new AddressLine(this.scope.street.get(), this.scope.number.get(), this.scope.complement.get(),
                this.scope.district.get());
        return new AddressValue(this.scope.cep.get(), line.compose());
    }

    /** The owner tries to save: marks the empty required fields; answers whether the address may be saved. */
    public boolean submit() {
        return this.form.submit();
    }

    /** Whether the address may be saved: an empty one may. */
    public boolean valid() {
        return this.form.valid();
    }

    /** Shown, with no way to change it. */
    public void setReadOnly(boolean readOnly) {
        this.scope.readOnly.set(readOnly);
    }

    // :: What the user types

    private void onCep(String typed) {
        var cep = BrDocuments.cep(typed);
        // what was typed is the field's already: the CEP changed when its digits did
        var changed = !cep.equals(this.lastCep);
        this.lastCep = cep;
        typed(this.scope.cep, cep);
        if (changed) {
            this.cepUnknown = false;
            if (BrDocuments.validCep(cep)) {
                startLookup(true);
            }
        }
    }

    private void onStreet(String typed) {
        typed(this.scope.street, TypedText.cut(typed, 80));
    }

    private void onNumber(String typed) {
        typed(this.scope.number, TypedText.cut(typed, 10));
    }

    private void onComplement(String typed) {
        typed(this.scope.complement, TypedText.cut(typed, AddressFormScope.COMPLEMENT_MAX));
    }

    private void onDistrict(String typed) {
        typed(this.scope.district, TypedText.cut(typed, 60));
    }

    private void onLookup() {
        if (BrDocuments.validCep(this.scope.cep.get())) {
            startLookup(true);
        }
    }

    /**
     * The user changed {@code field}, kept as {@code kept} (it goes back only when it had to be cut): the address to
     * save changed, which the owner is told; the checks run after.
     */
    private void typed(Prop<String> field, String kept) {
        field.set(kept);
        this.onChange.run();
    }

    /** A write that tells the owner when the address to save changed. */
    private void changing(Runnable write) {
        var before = read();
        write.run();
        if (!read().equals(before)) {
            this.onChange.run();
        }
    }

    // :: The lookup

    private void startLookup(boolean fill) {
        var cep = this.scope.cep.get();
        this.scope.looking.set(true);
        this.lookup.start(() -> {
            try {
                return new Looked(this.app.actions()
                        .run(new CepGet().withCep(cep))
                        .address(), fill);
            } catch (ApiException failure) {
                if (CustomerStructs.Error.CEP_NOT_FOUND.code()
                        .equals(failure.code())) {
                    return new Looked(null, fill);
                }
                throw failure;
            }
        });
    }

    private void looked(Looked looked) {
        this.scope.looking.set(false);
        var found = looked.address();
        this.cepUnknown = found == null;
        this.scope.city.set(found == null ? "" : found.city());
        this.scope.state.set(found == null ? "" : found.state());
        if (found != null && looked.fill()) {
            changing(() -> {
                this.scope.street.set(found.street());
                this.scope.district.set(found.district());
            });
        }
        this.form.check();
    }

    private void lookupFailed(Exception caught) {
        this.scope.looking.set(false);
        // unexpected: alerted as an action's failure is
        onActionFailure(caught);
    }

    // :: What is wrong

    /** The checks of the CEP (at once), the street with a CEP and the number with a street (once submitted). */
    private FormChecks<Message> checksOf(AddressFormScope s) {
        return new FormChecks<Message>(s).atOnce(s.cep, _ -> this.cepUnknown ? Messages.componentsAddressCepNotFound()
                : null)
                .atOnce(s.cep,
                        cep -> !cep.isEmpty() && !BrDocuments.validCep(cep) ? Messages.componentsAddressCepDigits()
                                : null)
                .onSubmit(s.street, street -> !s.cep.get()
                        .isEmpty() && street.isBlank() ? Messages.componentsAddressStreetRequired() : null)
                .onSubmit(s.number, number -> !s.street.get()
                        .isBlank() && number.isBlank() ? Messages.componentsAddressNumberRequired() : null);
    }
}

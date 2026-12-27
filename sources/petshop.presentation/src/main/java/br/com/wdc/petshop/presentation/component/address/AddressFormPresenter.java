package br.com.wdc.petshop.presentation.component.address;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractPresenter;
import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.api.customer.CepGet;
import br.com.wdc.petshop.api.customer.CepGet.CepAddress;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.PetshopApplication;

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

    /** The owner tried to save: the empty required fields are marked. */
    private boolean submitted;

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
        this.scope.onSyncCep.bind(this::onSyncCep);
        this.scope.onSyncStreet.bind(this::onSyncStreet);
        this.scope.onSyncNumber.bind(this::onSyncNumber);
        this.scope.onSyncComplement.bind(this::onSyncComplement);
        this.scope.onSyncDistrict.bind(this::onSyncDistrict);
        this.scope.onLookup.bind(this::onLookup);
    }

    /** Shows the stored address; a lookup on its way is dropped. The city and state come by {@link #complete}. */
    public void show(AddressValue value) {
        this.lookup.cancel();
        var parts = AddressLine.parse(value == null ? "" : value.address());
        this.scope.cep.set(value == null || value.cep() == null ? "" : value.cep());
        this.scope.street.set(parts.street());
        this.scope.number.set(parts.number());
        this.scope.complement.set(parts.complement());
        this.scope.district.set(parts.district());
        this.scope.city.set("");
        this.scope.state.set("");
        this.scope.looking.set(false);
        this.cepUnknown = false;
        this.submitted = false;
        mark();
    }

    /** Fills in the city and state of the CEP shown, leaving what was typed as it is. */
    public void complete() {
        if (this.scope.cep.get()
                .length() == 8 && this.scope.city.get()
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
        this.submitted = true;
        mark();
        return valid();
    }

    /** Whether the address may be saved: an empty one may. */
    public boolean valid() {
        var cep = this.scope.cep.get();
        var street = this.scope.street.get()
                .trim();
        return cepError() == null && !(!cep.isEmpty() && street.isEmpty()) && !(!street.isEmpty() && this.scope.number
                .get()
                .trim()
                .isEmpty());
    }

    /** Shown, with no way to change it. */
    public void setReadOnly(boolean readOnly) {
        this.scope.readOnly.set(readOnly);
    }

    // :: What the user types

    private void onSyncCep(String typed) {
        var cep = (typed == null ? "" : typed).replaceAll("\\D", "");
        if (cep.length() > 8) {
            cep = cep.substring(0, 8);
        }
        var changed = !cep.equals(this.scope.cep.get());
        typed(this.scope.cep, typed, cep);
        if (changed) {
            this.cepUnknown = false;
            mark();
            if (cep.length() == 8) {
                startLookup(true);
            }
        }
    }

    private void onSyncStreet(String typed) {
        typed(this.scope.street, typed, cut(typed, 80));
    }

    private void onSyncNumber(String typed) {
        typed(this.scope.number, typed, cut(typed, 10));
    }

    private void onSyncComplement(String typed) {
        typed(this.scope.complement, typed, cut(typed, AddressFormScope.COMPLEMENT_MAX));
    }

    private void onSyncDistrict(String typed) {
        typed(this.scope.district, typed, cut(typed, 60));
    }

    private void onLookup() {
        if (this.scope.cep.get()
                .length() == 8) {
            startLookup(true);
        }
    }

    /**
     * What the user typed into {@code field}, kept as {@code kept}: silently when it is what the field shows already
     * (the view has it), drawn again when it had to be cut. Tells the owner when the address to save changed.
     */
    private void typed(Prop<String> field, String typed, String kept) {
        changing(() -> {
            if (kept.equals(typed)) {
                field.setSilently(kept);
            } else {
                field.set(kept);
            }
        });
        if (this.submitted) {
            mark();
        }
    }

    /** A write that tells the owner when the address to save changed. */
    private void changing(Runnable write) {
        var before = read();
        write.run();
        if (!read().equals(before)) {
            this.onChange.run();
        }
    }

    private static String cut(String typed, int max) {
        var text = typed == null ? "" : typed;
        return text.length() > max ? text.substring(0, max) : text;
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
        mark();
    }

    private void lookupFailed(Exception caught) throws Exception {
        this.scope.looking.set(false);
        throw caught;
    }

    // :: What is wrong

    private Message cepError() {
        var cep = this.scope.cep.get();
        if (this.cepUnknown) {
            return Messages.componentsAddressCepNotFound();
        }
        return !cep.isEmpty() && cep.length() != 8 ? Messages.componentsAddressCepDigits() : null;
    }

    /** The marks of the fields: the CEP's at once, the required ones once the owner tried to save. */
    private void mark() {
        var street = this.scope.street.get()
                .trim();
        var streetMissing = !this.scope.cep.get()
                .isEmpty() && street.isEmpty();
        var numberMissing = !street.isEmpty() && this.scope.number.get()
                .trim()
                .isEmpty();
        this.scope.cepError.set(cepError());
        this.scope.streetError.set(this.submitted && streetMissing ? Messages.componentsAddressStreetRequired() : null);
        this.scope.numberError.set(this.submitted && numberMissing ? Messages.componentsAddressNumberRequired() : null);
    }
}

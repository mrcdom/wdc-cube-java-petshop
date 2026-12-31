package br.com.wdc.petshop.presentation.component.customerpicker;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;

/**
 * What the customer picker draws ({@link CustomerPickerPresenter}): a search field with the customers it found, or the
 * customer chosen with a way to clear it. The view words an option by its name and its CPF (or, without one, its
 * phone).
 */
public class CustomerPickerScope extends Scope {

    public static final String CLASS_ID = "7b2d40e9c1a6";

    /** The field's label. */
    public final Prop<Message> caption = prop("caption", Messages.componentsCustomerPickerCaption());

    /** What the empty field says. */
    public final Prop<Message> placeholder = prop("placeholder", Messages.componentsCustomerPickerEmpty());

    /** The text {@link #options} were found for; the view shows them while it is still what was typed. */
    public final Prop<String> searched = prop("searched", "");

    /** The customers found for {@link #searched}. */
    public final Prop<List<CustomerOption>> options = prop("options", List.of());

    /** A search is on its way. */
    public final Prop<Boolean> loading = prop("loading", false);

    /** The customer chosen; {@code null}: none. */
    public final Prop<CustomerOption> selected = prop("selected");

    /** Shown, with no way to change it (a profile that may not). */
    public final Prop<Boolean> readOnly = prop("readOnly", false);

    /** What is wrong with the choice, under the field (a required one missing); {@code null}: nothing. */
    public final Prop<Message> errorMessage = prop("errorMessage");

    /** Searches the customers for what was typed: two letters at least. */
    public final EventOf<String> onSearch = eventOf(1, FormParam.asString("p.text"));

    /** Chooses a customer found. */
    public final EventOf<Long> onPick = eventOf(2, FormParam.asLong("p.customerId"));

    /** Clears the choice. */
    public final Event onClear = event(3);

    /** A customer as the picker offers them. */
    public static final class CustomerOption {

        public Long id;

        public String name;

        /** Digits only; empty when none. */
        public String cpf;

        /** The main phone, digits only; empty when none. */
        public String phone;

        public CustomerOption() {
        }

        public CustomerOption(Long id, String name, String cpf, String phone) {
            this.id = id;
            this.name = name;
            this.cpf = cpf;
            this.phone = phone;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof CustomerOption that && Objects.equals(this.id, that.id) && Objects.equals(
                    this.name, that.name) && Objects.equals(this.cpf, that.cpf)
                    && Objects.equals(this.phone,
                            that.phone);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name, this.cpf, this.phone);
        }
    }
}

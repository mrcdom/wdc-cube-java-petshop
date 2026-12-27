package br.com.wdc.petshop.presentation.presenter.restricted.customers.form;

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
 * What the customer form draws ({@link CustomerFormPresenter}): the same in the new registration's dialog and in the
 * record's Data tab. What the user types comes back as it is typed (silent events); the address and the referral are
 * components, drawn by their own views.
 */
public class CustomerFormScope extends Scope {

    public static final String CLASS_ID = "f3a7e1c09d24";

    public final Prop<String> name = prop("");

    /** Digits only. */
    public final Prop<String> cpf = prop("");

    /** The main phone, digits only. */
    public final Prop<String> phone = prop("");

    /** Another phone, digits only; empty when none. */
    public final Prop<String> phone2 = prop("");

    public final Prop<String> email = prop("");

    public final Prop<Boolean> marketing = prop(false);

    /** The unit they register at: one of {@link #units}. */
    public final Prop<Long> unitId = prop();

    /** The units to choose from: the user's. */
    public final Prop<List<UnitChoice>> units = prop(List.of());

    /** The address (a component). */
    public final Prop<Scope> address = prop();

    /** Who referred them (a component). */
    public final Prop<Scope> referrer = prop();

    /** Shown, with no way to change it (a profile that may not). */
    public final Prop<Boolean> readOnly = prop(false);

    /** A save is on its way. */
    public final Prop<Boolean> saving = prop(false);

    /** Changed since it was shown or saved. */
    public final Prop<Boolean> dirty = prop(false);

    /** What is wrong with each field; {@code null}: nothing. */
    public final Prop<Message> nameError = prop();

    public final Prop<Message> cpfError = prop();

    public final Prop<Message> phoneError = prop();

    public final Prop<Message> phone2Error = prop();

    public final Prop<Message> emailError = prop();

    /** Why the last save was refused. */
    public final ErrorProp<Message> error = errorProp();

    /** What the user types in each field, as they type it. */
    public final EventOf<String> onSyncName = silentEventOf(1, FormParam.asString("p.name"));

    public final EventOf<String> onSyncCpf = silentEventOf(2, FormParam.asString("p.cpf"));

    public final EventOf<String> onSyncPhone = silentEventOf(3, FormParam.asString("p.phone"));

    public final EventOf<String> onSyncPhone2 = silentEventOf(4, FormParam.asString("p.phone2"));

    public final EventOf<String> onSyncEmail = silentEventOf(5, FormParam.asString("p.email"));

    public final EventOf<Boolean> onSyncMarketing = silentEventOf(6, FormParam.of("p.marketing",
            value -> Boolean.TRUE.equals(value) || "true".equals(String.valueOf(value))));

    /** The unit chosen, by its id. */
    public final EventOf<Long> onSyncUnit = silentEventOf(7, FormParam.asLong("p.unitId"));

    /** Saves: the owner decides what comes next. */
    public final Event onSave = event(8);

    /** Gives up. */
    public final Event onCancel = event(9);

    /** A unit to register at: the view words it as {@code name (state)}. */
    public static final class UnitChoice {

        public Long id;

        public String name;

        public String state;

        public UnitChoice() {
        }

        public UnitChoice(Long id, String name, String state) {
            this.id = id;
            this.name = name;
            this.state = state;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof UnitChoice that && Objects.equals(this.id, that.id) && Objects.equals(this.name,
                    that.name) && Objects.equals(this.state, that.state);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name, this.state);
        }
    }
}

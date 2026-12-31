package br.com.wdc.petshop.presentation.presenter.restricted.customers.form;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.FieldProp;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.MarkedField;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/**
 * What the customer form draws ({@link CustomerFormPresenter}): the same in the new registration's dialog and in the
 * record's Data tab. Each field comes back as it is typed (a live form field, framework ADR 0126), which marks the form
 * changed; the address and the referral are components, drawn by their own views.
 */
public class CustomerFormScope extends Scope {

    public static final String CLASS_ID = "f3a7e1c09d24";

    public final MarkedField<String, Message> name = markedLiveField(1, FormParam.asString("name"), "");

    /** Digits only. */
    public final MarkedField<String, Message> cpf = markedLiveField(2, FormParam.asString("cpf"), "");

    /** The main phone, digits only. */
    public final MarkedField<String, Message> phone = markedLiveField(3, FormParam.asString("phone"), "");

    /** Another phone, digits only; empty when none. */
    public final MarkedField<String, Message> phone2 = markedLiveField(4, FormParam.asString("phone2"), "");

    public final MarkedField<String, Message> email = markedLiveField(5, FormParam.asString("email"), "");

    public final FieldProp<Boolean> marketing = liveField(6, FormParam.of("marketing",
            value -> Boolean.TRUE.equals(value) || "true".equals(String.valueOf(value))), false);

    /** The unit they register at: one of {@link #units}. */
    public final FieldProp<Long> unitId = liveField(7, FormParam.asLong("unitId"), null);

    /** The units to choose from: the user's. */
    public final Prop<List<UnitChoice>> units = prop("units", List.of());

    /** The address (a component). */
    public final Prop<Scope> address = prop("address");

    /** Who referred them (a component). */
    public final Prop<Scope> referrer = prop("referrer");

    /** Shown, with no way to change it (a profile that may not). */
    public final Prop<Boolean> readOnly = prop("readOnly", false);

    /** A save is on its way. */
    public final Prop<Boolean> saving = prop("saving", false);

    /** Changed since it was shown or saved. */
    public final Prop<Boolean> dirty = prop("dirty", false);

    /** Why the last save was refused. */
    public final ErrorProp<Message> error = errorProp("error");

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

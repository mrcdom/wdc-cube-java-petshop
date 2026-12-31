package br.com.wdc.petshop.presentation.presenter.restricted.settings.user;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.EventOf2;
import br.com.wdc.framework.cube.FieldProp;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.i18n.Message;

/** A user's dialog ({@link SettingsUserPresenter}): their name, login, profile, stores and a new password. */
public class SettingsUserScope extends Scope {

    public static final String CLASS_ID = "7e119f6093c9";

    /** The user (from the address); {@code null}: a new one. */
    public final Prop<Long> userId = prop("userId");

    /** The signed-in user themselves: they change neither their profile nor delete themselves. */
    public final Prop<Boolean> isSelf = prop("isSelf", false);

    public final Prop<Boolean> loading = prop("loading", false);

    /** As typed. */
    public final FieldProp<String> name = field(FormParam.asString("name"), "");

    /** A new user's only: the others' does not change. */
    public final FieldProp<String> login = field(FormParam.asString("login"), "");

    /** MANAGER, RECEPTIONIST, VETERINARIAN, GROOMER or CASHIER. */
    public final Prop<Profile> profile = prop("profile", Profile.RECEPTIONIST);

    /** The stores to check. */
    public final Prop<List<UnitCheck>> units = prop("units", List.of());

    /**
     * Counts the times the view is to clear the password it holds: a save that went through, another user. The password
     * is never the scope's, which goes back to the client whole (framework ADR 0126): it goes with the save.
     */
    public final Prop<Integer> passwordResets = prop("passwordResets", 0);

    public final Prop<Boolean> saving = prop("saving", false);

    /** How the last save went, and whether it failed (kept: a failed navigation keeps it). */
    public final Prop<Message> message = keptProp("message", null);

    public final Prop<Boolean> messageIsError = keptProp("messageIsError", false);

    public final Event onClose = event(1);

    public final EventOf<Profile> onProfile = eventOf(5, FormParam.asEnum("p.profile", Profile.class));

    /** A store checked (1) or not (0). */
    public final EventOf2<Long, Integer> onUnit = eventOf2(6, FormParam.asLong("p.unitId"), FormParam.asInt("p.on"));

    /** Saves, with the new password as typed (empty keeps it), ciphered over the connection. */
    public final EventOf<String> onSave = eventOf(7, FormParam.ciphered("p.password"));

    /** Deletes once confirmed. */
    public final Event onDelete = event(8);

    /** A store, checked or not */
    public static final class UnitCheck {

        public Long id;

        public String name;

        public Boolean checked;

        public UnitCheck() {
        }

        public UnitCheck(Long id, String name, Boolean checked) {
            this.id = id;
            this.name = name;
            this.checked = checked;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof UnitCheck that && Objects.equals(this.id, that.id) && Objects.equals(this.name,
                    that.name) && Objects.equals(this.checked, that.checked);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name, this.checked);
        }
    }
}

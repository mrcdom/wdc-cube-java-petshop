package br.com.wdc.petshop.presentation.presenter.restricted.settings.user;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.EventOf2;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.i18n.Message;

/** A user's dialog ({@link SettingsUserPresenter}): their name, login, profile, stores and a new password. */
public class SettingsUserScope extends Scope {

    public static final String CLASS_ID = "7e119f6093c9";

    /** The user (from the address); {@code null}: a new one. */
    public final Prop<Long> userId = prop();

    /** The signed-in user themselves: they change neither their profile nor delete themselves. */
    public final Prop<Boolean> isSelf = prop(false);

    public final Prop<Boolean> loading = prop(false);

    /** As typed. */
    public final Prop<String> name = prop("");

    /** A new user's only: the others' does not change. */
    public final Prop<String> login = prop("");

    /** MANAGER, RECEPTIONIST, VETERINARIAN, GROOMER or CASHIER. */
    public final Prop<Profile> profile = prop(Profile.RECEPTIONIST);

    /** The stores to check. */
    public final Prop<List<UnitCheck>> units = prop(List.of());

    /** A new password as typed; empty keeps it. Never in the address. */
    public final Prop<String> password = prop("");

    public final Prop<Boolean> saving = prop(false);

    /** How the last save went, and whether it failed (kept: a failed navigation keeps it). */
    public final Prop<Message> message = keptProp(null);

    public final Prop<Boolean> messageIsError = keptProp(false);

    public final Event onClose = event(1);

    /** The name, the login and the password as typed: silent. */
    public final EventOf<String> onSyncName = eventOf(2, FormParam.asString("p.text"));

    public final EventOf<String> onSyncLogin = eventOf(3, FormParam.asString("p.text"));

    public final EventOf<String> onSyncPassword = eventOf(4, FormParam.asString("p.text"));

    public final EventOf<Profile> onProfile = eventOf(5, FormParam.asEnum("p.profile", Profile.class));

    /** A store checked (1) or not (0). */
    public final EventOf2<Long, Integer> onUnit = eventOf2(6, FormParam.asLong("p.unitId"), FormParam.asInt("p.on"));

    public final Event onSave = event(7);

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

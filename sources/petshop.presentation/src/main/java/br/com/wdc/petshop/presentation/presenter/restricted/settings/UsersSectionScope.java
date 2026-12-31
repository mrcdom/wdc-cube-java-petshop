package br.com.wdc.petshop.presentation.presenter.restricted.settings;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.i18n.Message;

/** The users and profiles ({@link UsersSectionPresenter}): the staff, by name; a row opens the user's dialog. */
public class UsersSectionScope extends Scope {

    public static final String CLASS_ID = "68bdce27c9d9";

    public final Prop<Boolean> loading = prop("loading", true);

    public final Prop<Boolean> ready = prop("ready", false);

    public final ErrorProp<Message> error = errorProp("error");

    public final Event onRetry = event(1);

    /** How the last change went (kept: a failed navigation keeps it). */
    public final Prop<Message> message = keptProp("message", null);

    public final Prop<Boolean> messageIsError = keptProp("messageIsError", false);

    public final Prop<Boolean> saving = prop("saving", false);

    public final Prop<List<UserItem>> rows = prop("rows", List.of());

    public final EventOf<Long> onOpenUser = eventOf(2, FormParam.asLong("p.userId"));

    public final Event onNewUser = event(3);

    /** A user of the staff */
    public static final class UserItem {

        public Long id;

        public String name;

        public String login;

        /** MANAGER, RECEPTIONIST, VETERINARIAN, GROOMER or CASHIER */
        public Profile profile;

        /** The names of the stores they work in */
        public List<String> units;

        public UserItem() {
        }

        public UserItem(Long id, String name, String login, Profile profile, List<String> units) {
            this.id = id;
            this.name = name;
            this.login = login;
            this.profile = profile;
            this.units = units;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof UserItem that && Objects.equals(this.id, that.id) && Objects.equals(this.name,
                    that.name) && Objects.equals(this.login, that.login)
                    && Objects.equals(this.profile,
                            that.profile)
                    && Objects.equals(this.units, that.units);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name, this.login, this.profile, this.units);
        }
    }
}

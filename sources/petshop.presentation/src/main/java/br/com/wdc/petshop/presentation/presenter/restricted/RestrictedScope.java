package br.com.wdc.petshop.presentation.presenter.restricted;

import java.util.List;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.framework.cube.ScopesProp;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.presentation.presenter.restricted.structs.UnitOption;
import br.com.wdc.petshop.presentation.presenter.restricted.tour.TourPresenter;

/** What the store's shell draws ({@link RestrictedPresenter}): the header (who, the unit), the menu and the body. */
public class RestrictedScope extends Scope {

    public static final String CLASS_ID = "e93a0b7c4d58";

    /** An item of the sections' menu: a segment with its own action, bound to its section. */
    public static class NavItemScope extends Scope {

        public static final String CLASS_ID = "2f6e9d14c0ab";

        /** The section's id: the icon's name. */
        public final Prop<String> icon = prop("icon", "");

        public final Prop<Message> label = prop("label");

        /** The section on show. */
        public final Prop<Boolean> current = prop("current", false);

        public final Event onSelect = event(1);
    }

    public final Prop<String> userName = prop("userName", "");

    public final Prop<String> userInitials = prop("userInitials", "");

    /** The avatar's hue, 0 to 359. */
    public final Prop<Integer> userHue = prop("userHue", 0);

    /** What the user does, by name ("Manager"). */
    public final Prop<Message> profileLabel = prop("profileLabel");

    /** The units the user works in, for the picker. */
    public final Prop<List<UnitOption>> units = prop("units", List.of());

    /** The unit being worked in. */
    public final Prop<Long> unitId = prop("unitId");

    /** The sections the profile enters, in the menu's order. */
    public final ScopesProp<NavItemScope> menu = scopes("menu");

    /** The section's screen. */
    public final Prop<Scope> content = prop("content");

    /** The menu open (icons and names) or collapsed (icons only): the user's preference, kept in the client. */
    public final Prop<Boolean> menuExpanded = prop("menuExpanded", true);

    /**
     * The open tour: control state of the shell, in a prop so a failed navigation brings it back (framework ADR 0037);
     * {@code transient}, so it does not go to the view.
     */
    public final transient Prop<TourPresenter> tour = prop("tour");

    /** Works in another of the user's units. */
    public final EventOf<Long> onSelectUnit = eventOf(1, FormParam.asLong("p.unitId"));

    public final Event onSignOut = event(2);

    public final Event onOpenTour = event(3);

    /** Opens or collapses the menu. */
    public final Event onToggleMenu = event(4);
}

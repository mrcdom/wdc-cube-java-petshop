package br.com.wdc.petshop.presentation.presenter.restricted;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.api.profile.ProfileQuery.Profile;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.StorageKeys;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedScope.NavItemScope;
import br.com.wdc.petshop.presentation.presenter.restricted.structs.UnitOption;
import br.com.wdc.petshop.presentation.presenter.restricted.tour.TourPresenter;

/**
 * The store's guard and shell. Without a session it sends to the sign-in, carrying where the user was going; with
 * one, it draws the header (who, the unit picker), the profile's menu, and offers its body to the sections' screens,
 * each of which asks it to enter ({@link #allowEntry}), which also marks the section in the menu. The unit is the context of everything open: switching it is a
 * trip to the same address with the new unit, so each presenter on the path reloads what depended on it.
 */
public class RestrictedPresenter extends AbstractCubePresenter<PetshopApplication, RestrictedScope> {

    private final ScopeSlot contentSlot = this.scope.content::set;

    /**
     * The open tour: control state, in a prop so a failed navigation brings it back (framework ADR 0037). Not the
     * scope's: the view never sees it.
     */
    private final Prop<TourPresenter> tour;

    /** The modal layer, from the level above on each trip: a field, since the tour opens outside a navigation too. */
    private ScopeSlot modalSlot;

    public RestrictedPresenter(PetshopApplication app) {
        super(app, new RestrictedScope());
        this.tour = this.scope.tour;
        this.scope.onSelectUnit.bind(this::onSelectUnit);
        this.scope.onSignOut.bind(this::onSignOut);
        this.scope.onOpenTour.bind(this::onOpenTour);
        this.scope.onToggleMenu.bind(this::onToggleMenu);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var profile = this.app.getProfile();
        if (profile == null) {
            // where the user was going, whole, for the sign-in to bring them back to it (framework ADR 0108); the
            // refused address leaves no entry in the history
            new SignInKeys(this.app).withNext(intent.toString())
                    .flipReplacing();
            return false;
        }

        var keys = new RestrictedKeys(this.app, intent);
        keys.withShell(this);
        if (initialization) {
            this.scope.menuExpanded.set(!"collapsed".equals(this.app.clientPersistentStore()
                    .get(StorageKeys.MENU)));
        }
        this.showProfile(profile);
        this.scope.unitId.set(unitOf(keys.unit(), profile));
        keys.showInParent(this.scope);

        if (deepest) {
            // the store alone is no screen: the profile's first section, with the intent in transit
            this.app.flip(landingOf(profile), intent);
            return false;
        }
        // the tour is a dialog of the shell over the screen, which stays on the path behind it
        this.modalSlot = keys.modalSlot();
        this.arrangeTour(keys.tour());
        keys.withParentSlot(this.contentSlot);
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        var profile = this.app.getProfile();
        var unit = this.scope.unitId.get();
        // the user's default unit stays out of the address
        var keys = new RestrictedKeys(this.app, intent)
                .withUnit(profile != null && !Objects.equals(unit, defaultUnitOf(profile)) ? unit : null);
        var open = this.tour.get();
        keys.withTour(open != null && !open.isReleased() ? open.page() : null);
    }

    /** The unit being worked in. */
    public Long unitId() {
        return this.scope.unitId.get();
    }

    /**
     * Asked by each section's screen first thing in its {@code applyParameters}, before it loads anything: whether the
     * profile enters {@code section}. If not, it sends the navigation in transit to the profile's first section.
     */
    public boolean allowEntry(Section section, CubeIntent intent) {
        var profile = this.app.getProfile();
        if (profile != null && section.admits(profile.profile())) {
            this.markCurrent(section);
            return true;
        }
        this.app.flip(profile != null ? landingOf(profile) : RestrictedKeys.PLACE, intent);
        return false;
    }

    /** Closes the tour: the same screen, with no navigation. Called by the tour's own close. */
    public void closeTour() {
        this.arrangeTour(null);
        this.app.updateHistory();
    }

    // :: Events

    /**
     * Only the shell knows the unit changed, and everything open depends on it: a trip to the same address with the
     * new unit, so each presenter on the path compares it with what it loaded. A failed trip gives the old unit back.
     */
    private void onSelectUnit(Long unitId) {
        var profile = this.app.getProfile();
        if (profile == null || unitId == null || Objects.equals(unitId, this.scope.unitId.get())
                || profile.units()
                        .stream()
                        .noneMatch(unit -> Objects.equals(unit.id(), unitId))) {
            return;
        }
        var keys = new RestrictedKeys(this.app, this.app.newIntent())
                .withUnit(Objects.equals(unitId, defaultUnitOf(profile)) ? null : unitId);
        this.app.flip(keys.intent());
    }

    private void onSignOut() {
        this.app.endSession();
        new SignInKeys(this.app).flipReplacing();
    }

    /** Opens the tour over the screen: the same screen, with no navigation. */
    private void onOpenTour() {
        this.arrangeTour(1);
        this.app.updateHistory();
    }

    /** Opens or collapses the menu, and the client remembers it. */
    private void onToggleMenu() {
        var expanded = !Boolean.TRUE.equals(this.scope.menuExpanded.get());
        this.scope.menuExpanded.set(expanded);
        var store = this.app.clientPersistentStore();
        if (expanded) {
            store.remove(StorageKeys.MENU);
        } else {
            store.set(StorageKeys.MENU, "collapsed");
        }
    }

    // :: Internals

    /** Opens the tour at {@code page}, or closes it ({@code null}); the one closed is released after the commit. */
    private void arrangeTour(Integer page) {
        var current = this.tour.get();
        if (current != null && current.isReleased()) {
            current = null;
        }
        if (page == null) {
            if (current != null) {
                this.tour.set(null);
                this.releaseChild(current);
            }
            return;
        }
        if (current == null) {
            current = new TourPresenter(this);
            this.tour.set(current);
        }
        current.show(page, this.modalSlot);
    }

    /**
     * The header and the menu of the profile. The units are set again only when they changed; the menu items that
     * stay are the same scopes.
     */
    private void showProfile(Profile profile) {
        this.scope.userName.set(profile.name());
        this.scope.userInitials.set(profile.initials());
        this.scope.userHue.set(profile.hue());
        this.scope.profileLabel.set(profileLabelOf(profile.profile()));
        this.scope.units.set(profile.units()
                .stream()
                .map(unit -> UnitOption.of(unit.id(), unit.name() + " (" + unit.state() + ")"))
                .toList());

        var current = this.scope.menu.get();
        var menu = new ArrayList<NavItemScope>();
        for (var section : Section.of(profile.profile())) {
            var kept = current == null ? null
                    : current.stream()
                            .filter(item -> section.id()
                                    .equals(item.icon.get()))
                            .findFirst()
                            .orElse(null);
            menu.add(kept != null ? kept : this.navItem(section));
        }
        if (current == null || !menu.equals(current)) {
            this.scope.menu.set(List.copyOf(menu));
        }
    }

    private NavItemScope navItem(Section section) {
        var item = new NavItemScope();
        item.icon.set(section.id());
        item.label.set(section.label());
        // the row's event names no section: the binding tells it which
        item.onSelect.bind(() -> onSelect(section));
        return item;
    }

    private void onSelect(Section section) {
        this.app.flip(section.place(), new RestrictedKeys(this.app).intent());
    }

    /** The menu marks {@code section} as the one on show. */
    private void markCurrent(Section section) {
        for (var item : this.scope.menu.get()) {
            item.current.set(section.id()
                    .equals(item.icon.get()));
        }
    }

    /** The unit asked for, if it is one of the user's (the list comes from the session); otherwise their default. */
    private static Long unitOf(Long requested, Profile profile) {
        if (requested != null && profile.units()
                .stream()
                .anyMatch(unit -> Objects.equals(unit.id(), requested))) {
            return requested;
        }
        return defaultUnitOf(profile);
    }

    /** The user's default unit, the first: it stays out of the address. */
    private static Long defaultUnitOf(Profile profile) {
        return profile.units()
                .isEmpty() ? null
                        : profile.units()
                                .getFirst()
                                .id();
    }

    /** The profile's first section; the first of all for a profile that enters none. */
    private static CubePlace landingOf(Profile profile) {
        var sections = Section.of(profile.profile());
        return (sections.isEmpty() ? Section.values()[0] : sections.getFirst()).place();
    }

    private static Message profileLabelOf(String profile) {
        return switch (profile == null ? "" : profile) {
        case "MANAGER" -> Messages.profilesManager();
        case "RECEPTIONIST" -> Messages.profilesReceptionist();
        case "VETERINARIAN" -> Messages.profilesVeterinarian();
        case "GROOMER" -> Messages.profilesGroomer();
        case "CASHIER" -> Messages.profilesCashier();
        default -> Message.of("profiles." + profile.toLowerCase(java.util.Locale.ROOT));
        };
    }
}

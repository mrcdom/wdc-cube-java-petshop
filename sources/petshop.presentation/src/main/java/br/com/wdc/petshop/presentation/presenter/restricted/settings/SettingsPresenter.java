package br.com.wdc.petshop.presentation.presenter.restricted.settings;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.unit.UnitStructs.UnitDetail;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockPresenter;

/**
 * The settings: the store's details, its hours and holidays, the users and profiles, and the reader's appearance. A
 * section is a child of this screen, made on its first visit and kept alive (going back to it finds what was typed);
 * the section on show is this screen's parameter. Switching it makes no new place: the screen's state and its address.
 */
public class SettingsPresenter extends AbstractCubePresenter<PetshopApplication, SettingsScope> {

    /** The live sections, by name; replaced, never changed in place. */
    private final Prop<Map<SettingsSection, SettingsSectionPresenter<?, ?>>> alive = state("alive", Map.of());

    private final Prop<Long> unitId = state("unitId");

    /** The unit as last read or saved: a section's save keeps what another section shows. */
    private UnitDetail unit;

    public SettingsPresenter(PetshopApplication app) {
        super(app, new SettingsScope());
        this.scope.onSelectSection.bind(this::onSelectSection);
    }

    /** The unit the sections of a unit work on: the shell's. */
    Long unitId() {
        return this.unitId.get();
    }

    /** The unit as last read or saved, when it is the one at hand. */
    UnitDetail unit() {
        return this.unit != null && Objects.equals(this.unit.id(), this.unitId.get()) ? this.unit : null;
    }

    void unitRead(UnitDetail unit) {
        this.unit = unit;
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new SettingsKeys(this.app, intent);
        var shell = keys.shell();
        if (!shell.allowEntry(Section.SETTINGS, intent)) {
            return false;
        }
        keys.withOwner(this);
        this.unitId.set(shell.unitId());
        this.scope.unitName.set(StockPresenter.unitNameOf(this.app, this.unitId.get()));
        activate(keys.section());
        keys.showInParent(this.scope);
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new SettingsKeys(this.app, intent).withSection(this.scope.section.get());
    }

    /** A user's dialog saved or deleted one: the list reads them again. */
    public void refreshUsers() {
        var users = this.alive.get()
                .get(SettingsSection.USERS);
        if (users != null && !users.isReleased()) {
            users.reload();
        }
    }

    /**
     * Something the profile shows was saved (a unit's name, the user's own name or units): the profile is read again,
     * and the list of users with it; the caller then goes where it is again, for the shell to show it.
     */
    public void profileChanged() {
        this.app.refreshProfile();
        refreshUsers();
    }

    private void onSelectSection(SettingsSection section) {
        if (section != null && section != this.scope.section.get()) {
            activate(section);
            this.app.replaceHistoryEntry();
        }
    }

    /** Makes the section on its first visit (all of them stay alive), and shows it. */
    private void activate(SettingsSection name) {
        var section = this.alive.get()
                .get(name);
        if (section == null || section.isReleased()) {
            section = switch (name) {
            case UNIT -> new UnitSectionPresenter(this);
            case HOURS -> new HoursSectionPresenter(this);
            case USERS -> new UsersSectionPresenter(this);
            case APPEARANCE -> new AppearanceSectionPresenter(this);
            };
            var live = new LinkedHashMap<>(this.alive.get());
            live.put(name, section);
            this.alive.set(live);
            slotOf(name).set(section.scope());
        }
        this.scope.section.set(name);
        section.activate();
    }

    private Prop<Scope> slotOf(SettingsSection name) {
        var s = this.scope;
        return switch (name) {
        case UNIT -> s.unit;
        case HOURS -> s.hours;
        case USERS -> s.users;
        case APPEARANCE -> s.appearance;
        };
    }
}

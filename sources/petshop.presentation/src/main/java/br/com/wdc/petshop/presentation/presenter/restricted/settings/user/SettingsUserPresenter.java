package br.com.wdc.petshop.presentation.presenter.restricted.settings.user;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.api.user.UserCreate;
import br.com.wdc.petshop.api.user.UserDelete;
import br.com.wdc.petshop.api.user.UserGet;
import br.com.wdc.petshop.api.user.UserQuery.UserRow;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.api.user.UserStructs.UserFields;
import br.com.wdc.petshop.api.user.UserUpdate;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.settings.SettingsKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.settings.SettingsPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.settings.user.SettingsUserScope.UnitCheck;

/**
 * A user's dialog, over the settings: the user in the address (none: a new one); the password typed is not, and goes
 * once saved. A save or a deletion tells the settings' list; a save of oneself reads the profile again.
 */
public class SettingsUserPresenter extends AbstractCubePresenter<PetshopApplication, SettingsUserScope> {

    private static final String LOGIN = "[a-z0-9._-]{3,20}";

    /** The modal layer, from the level above on each trip: the release takes the dialog away. */
    private ScopeSlot modalSlot;

    private SettingsPresenter owner;

    /** The user at hand (or on its way); "new" for a new one. */
    private final Prop<String> loadedFor = state("loadedFor");

    private final Delivery<UserRow> load = this.<UserRow>delivery(this::show, this::failed);

    public SettingsUserPresenter(PetshopApplication app) {
        super(app, new SettingsUserScope());
        var s = this.scope;
        s.onClose.bind(this::onClose);
        s.onProfile.bind(this::onProfile);
        s.onUnit.bind(this::onUnit);
        s.onSave.bind(this::onSave);
        s.onDelete.bind(this::onDelete);
    }

    private void onClose() {
        new SettingsKeys(this.app).flipReplacing();
    }

    private void onProfile(Profile profile) {
        if (profile != null && !Boolean.TRUE.equals(this.scope.isSelf.get())) {
            this.scope.profile.set(profile);
        }
    }

    private void onUnit(Long unitId, Integer on) {
        this.scope.units.set(this.scope.units.get()
                .stream()
                .map(unit -> unit.id.equals(unitId) ? new UnitCheck(unit.id, unit.name, on != null && on == 1) : unit)
                .toList());
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new SettingsUserKeys(this.app, intent);
        this.owner = keys.owner();
        var s = this.scope;
        s.userId.set(keys.user());
        var signature = keys.user() == null ? "new" : String.valueOf(keys.user());
        if (!signature.equals(this.loadedFor.get())) {
            this.loadedFor.set(signature);
            s.message.set(null);
            resetPassword();
            if (keys.user() == null) {
                show(null);
            } else {
                s.loading.set(true);
                var id = keys.user();
                this.load.start(() -> this.app.actions()
                        .run(new UserGet().withUserId(id))
                        .user());
            }
        }
        this.modalSlot = keys.modalSlot();
        this.modalSlot.setScope(s);
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new SettingsUserKeys(this.app, intent).withUser(this.scope.userId.get());
    }

    /** Only while the layer still shows this dialog: from one dialog to another, the next one holds it already. */
    @Override
    public void release() {
        if (this.modalSlot != null && this.app.getRootScope().modal.get() == this.scope) {
            this.modalSlot.setScope(null);
        }
        super.release();
    }

    /** The user on the form; {@code null}: a new one, a front desk of the first store. */
    private void show(UserRow user) {
        var s = this.scope;
        var profile = this.app.getProfile();
        var units = profile == null ? List.<br.com.wdc.petshop.api.profile.ProfileQuery.UnitSummary>of()
                : profile.units();
        s.loading.set(false);
        s.isSelf.set(user != null && profile != null && Objects.equals(user.id(), profile.id()));
        s.name.set(user == null ? "" : user.name());
        s.login.set(user == null ? "" : user.login());
        s.profile.set(user == null ? Profile.RECEPTIONIST : user.profile());
        s.units.set(units.stream()
                .map(unit -> new UnitCheck(unit.id(), unit.name(), user == null ? unit.id()
                        .equals(units.get(0)
                                .id())
                        : user.unitIds()
                                .contains(unit.id())))
                .toList());
    }

    private void failed(Exception caught) {
        this.loadedFor.set(null);
        this.scope.loading.set(false);
        say(caught instanceof ApiException refused ? ApiErrorMessages.of(refused) : Messages.settingsLoadFailed(),
                true);
    }

    private void say(Message message, boolean error) {
        this.scope.message.set(message);
        this.scope.messageIsError.set(error);
    }

    private void onSave(String typedPassword) {
        var s = this.scope;
        var isNew = s.userId.get() == null;
        var name = s.name.get()
                .strip();
        var unitIds = s.units.get()
                .stream()
                .filter(unit -> Boolean.TRUE.equals(unit.checked))
                .map(unit -> unit.id)
                .toList();
        var password = typedPassword == null ? "" : typedPassword;
        var problem = problemOf(name, isNew, unitIds, password);
        if (problem != null) {
            say(problem, true);
            return;
        }
        var fields = new UserFields(name, isNew ? login() : null, s.profile.get(), unitIds, password.isEmpty()
                ? null
                : password);
        UserRow saved;
        s.saving.set(true);
        try {
            saved = isNew ? this.app.actions()
                    .run(new UserCreate().withFields(fields))
                    .user()
                    : this.app.actions()
                            .run(new UserUpdate()
                                    .withUserId(s.userId.get())
                                    .withFields(fields))
                            .user();
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            say(ApiErrorMessages.of(refused), true);
            return;
        } finally {
            s.saving.set(false);
        }
        shown(saved, isNew);
    }

    /** What is wrong with the user to save, the first of: the name, the login, the profile, the units, the password. */
    private Message problemOf(String name, boolean isNew, List<Long> unitIds, String password) {
        if (name.length() < 3) {
            return Messages.settingsUserNameRequired();
        }
        if (isNew && !login().matches(LOGIN)) {
            return Messages.settingsUserLoginInvalid();
        }
        if (this.scope.profile.get() == null) {
            return Messages.settingsUserProfileRequired();
        }
        if (unitIds.isEmpty()) {
            return Messages.settingsUserUnitRequired();
        }
        return !password.isEmpty() && password.length() < 6 ? Messages.settingsUserPasswordShort() : null;
    }

    /** The user saved, shown: one's own profile read again; the settings' list told. */
    private void shown(UserRow saved, boolean isNew) {
        var s = this.scope;
        this.loadedFor.set(String.valueOf(saved.id()));
        s.userId.set(saved.id());
        resetPassword();
        say(Messages.settingsUserSaved(), false);
        if (Boolean.TRUE.equals(s.isSelf.get())) {
            // their name and stores are in the profile: read again, and the shell shows them
            if (this.owner != null) {
                this.owner.profileChanged();
            } else {
                this.app.refreshProfile();
            }
            show(saved);
            new SettingsUserKeys(this.app).flipReplacing();
            return;
        }
        show(saved);
        if (this.owner != null) {
            this.owner.refreshUsers();
        }
        if (isNew) {
            this.app.replaceHistoryEntry();
        }
    }

    /** Deletes once confirmed; back to the settings, in place of the user gone. */
    private void onDelete() {
        var s = this.scope;
        var id = s.userId.get();
        if (id == null || Boolean.TRUE.equals(s.isSelf.get())) {
            return;
        }
        this.app.getDialogs()
                .confirm(this, Messages.settingsUserConfirm(s.name.get()), Messages.settingsUserRemove(), yes -> {
                    if (Boolean.TRUE.equals(yes)) {
                        delete(id);
                    }
                });
    }

    private void delete(Long id) {
        try {
            this.app.actions()
                    .run(new UserDelete().withUserId(id));
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            say(ApiErrorMessages.of(refused), true);
            return;
        }
        if (this.owner != null) {
            this.owner.refreshUsers();
        }
        new SettingsKeys(this.app).flipReplacing();
    }

    /** The login as typed, which comes with the save: without spaces, in lower case. */
    private String login() {
        var typed = this.scope.login.get();
        return typed == null ? ""
                : typed.strip()
                        .toLowerCase(java.util.Locale.ROOT);
    }

    /** The view clears the password it holds. */
    private void resetPassword() {
        this.scope.passwordResets.set(this.scope.passwordResets.get() + 1);
    }
}

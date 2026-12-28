package br.com.wdc.petshop.presentation.presenter.restricted.settings;

import java.util.List;

import br.com.wdc.framework.commons.function.ThrowingSupplier;
import br.com.wdc.petshop.api.user.UserQuery;
import br.com.wdc.petshop.api.user.UserQuery.UserRow;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.i18n.PetshopMessages;
import br.com.wdc.petshop.presentation.presenter.restricted.settings.UsersSectionScope.UserItem;
import br.com.wdc.petshop.presentation.presenter.restricted.settings.user.SettingsUserKeys;

/** The users and profiles: the staff, as the action gives them (by name); the list does not depend on the unit. */
final class UsersSectionPresenter extends SettingsSectionPresenter<UsersSectionScope, List<UserRow>> {

    UsersSectionPresenter(SettingsPresenter owner) {
        this(owner, new UsersSectionScope());
    }

    private UsersSectionPresenter(SettingsPresenter owner, UsersSectionScope s) {
        super(owner, s, new SectionState(s.loading, s.ready, s.error, s.onRetry, s.message, s.messageIsError,
                s.saving));
        s.onOpenUser.bind(this::onOpenUser);
        s.onNewUser.bind(this::onNewUser);
    }

    private void onOpenUser(Long id) {
        if (id != null && id > 0) {
            new SettingsUserKeys(this.app).withUser(id)
                    .flip();
        }
    }

    private void onNewUser() {
        new SettingsUserKeys(this.app).withUser(null)
                .flip();
    }

    @Override
    protected String signature() {
        return "all";
    }

    @Override
    protected ThrowingSupplier<List<UserRow>> fetch() {
        return () -> this.app.actions()
                .run(new UserQuery())
                .users();
    }

    @Override
    protected void fill(List<UserRow> users) {
        this.scope.rows.set(users.stream()
                .map(user -> new UserItem(user.id(), user.name(), user.login(), user.profile(), user.unitIds()
                        .stream()
                        .map(this::unitName)
                        .toList()))
                .toList());
    }

    /** A store's name; one not among the user's, by its number ("Store 7"). */
    private String unitName(Long unitId) {
        var profile = this.app.getProfile();
        var name = profile == null ? null
                : profile.units()
                        .stream()
                        .filter(unit -> unit.id()
                                .equals(unitId))
                        .map(unit -> unit.name())
                        .findFirst()
                        .orElse(null);
        return name != null ? name
                : Messages.settingsUnitFallback(String.valueOf(unitId))
                        .in(PetshopMessages.language(this.app.clientLocale()
                                .language()));
    }
}

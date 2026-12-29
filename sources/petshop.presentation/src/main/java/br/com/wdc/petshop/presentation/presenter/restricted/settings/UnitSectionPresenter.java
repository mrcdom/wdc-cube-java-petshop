package br.com.wdc.petshop.presentation.presenter.restricted.settings;


import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.commons.function.ThrowingSupplier;
import br.com.wdc.petshop.api.unit.UnitGet;
import br.com.wdc.petshop.api.unit.UnitStructs.UnitDetail;
import br.com.wdc.petshop.api.unit.UnitStructs.UnitFields;
import br.com.wdc.petshop.api.unit.UnitUpdate;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.i18n.TypedNumbers;

/** The store's details: its name and monthly goal. A save writes every field, the hours and holidays as they stand. */
final class UnitSectionPresenter extends SettingsSectionPresenter<UnitSectionScope, UnitDetail> {

    UnitSectionPresenter(SettingsPresenter owner) {
        this(owner, new UnitSectionScope());
    }

    private UnitSectionPresenter(SettingsPresenter owner, UnitSectionScope s) {
        super(owner, s, new SectionState(s.loading, s.ready, s.error, s.onRetry, s.message, s.messageIsError,
                s.saving));
        s.onSave.bind(this::onSave);
    }

    @Override
    protected ThrowingSupplier<UnitDetail> fetch() {
        var id = this.owner.unitId();
        return () -> this.app.actions()
                .run(new UnitGet().withUnitId(id))
                .unit();
    }

    @Override
    protected void fill(UnitDetail data) {
        this.owner.unitRead(data);
        var s = this.scope;
        s.name.set(data.name());
        s.city.set(data.city());
        s.state.set(data.state());
        s.goal.set(TypedNumbers.reais(data.monthlyGoal() == null ? 0 : data.monthlyGoal(), this.app.language()));
    }

    private void onSave() {
        var s = this.scope;
        var unit = this.owner.unit();
        if (unit == null) {
            return;
        }
        var name = s.name.get()
                .strip();
        if (name.length() < 2) {
            say(Messages.settingsUnitNameRequired(), true);
            return;
        }
        var goal = TypedNumbers.longCents(s.goal.get(), this.app.language());
        if (goal == null) {
            say(Messages.settingsUnitGoalInvalid(), true);
            return;
        }
        UnitDetail saved;
        saving(true);
        try {
            saved = this.app.actions()
                    .run(new UnitUpdate()
                            .withUnitId(unit.id())
                            .withFields(new UnitFields(name, goal, unit.hours(), unit.holidays())))
                    .unit();
        } catch (ApiException refused) {
            refused(refused);
            return;
        } finally {
            saving(false);
        }
        fill(saved);
        say(Messages.settingsUnitSaved(), false);
        // the unit's name is in the profile (the shell's picker, this screen's title)
        this.owner.profileChanged();
        new SettingsKeys(this.app).flipReplacing();
    }
}

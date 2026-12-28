package br.com.wdc.petshop.presentation.presenter.restricted.settings;

import java.math.BigDecimal;
import java.math.RoundingMode;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.commons.function.ThrowingSupplier;
import br.com.wdc.petshop.api.unit.UnitGet;
import br.com.wdc.petshop.api.unit.UnitStructs.UnitDetail;
import br.com.wdc.petshop.api.unit.UnitStructs.UnitFields;
import br.com.wdc.petshop.api.unit.UnitUpdate;
import br.com.wdc.petshop.i18n.Messages;

/** The store's details: its name and monthly goal. A save writes every field, the hours and holidays as they stand. */
final class UnitSectionPresenter extends SettingsSectionPresenter<UnitSectionScope, UnitDetail> {


    UnitSectionPresenter(SettingsPresenter owner) {
        this(owner, new UnitSectionScope());
    }

    private UnitSectionPresenter(SettingsPresenter owner, UnitSectionScope s) {
        super(owner, s, new SectionState(s.loading, s.ready, s.error, s.onRetry, s.message, s.messageIsError,
                s.saving));
        s.onSyncName.bind(this::onSyncName);
        s.onSyncGoal.bind(this::onSyncGoal);
        s.onSave.bind(this::onSave);
    }

    private void onSyncName(String text) {
        this.scope.name.setSilently(text == null ? "" : text);
    }

    private void onSyncGoal(String text) {
        this.scope.goal.setSilently(text == null ? "" : text);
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
        s.goal.set(BigDecimal.valueOf(data.monthlyGoal() == null ? 0 : data.monthlyGoal(), 2)
                .toPlainString());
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
        var goal = cents(s.goal.get());
        if (goal == null) {
            say(Messages.settingsUnitGoalInvalid(), true);
            return;
        }
        UnitDetail saved;
        saving(true);
        try {
            saved = this.app.actions()
                    .run(new UnitUpdate().withUnitId(unit.id())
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

    /** Reais as typed ({@code 180000.00}, {@code 180.000,00}), in cents; {@code null}: no amount, or a negative one. */
    static Long cents(String text) {
        var typed = text == null ? "" : text.strip()
                .replace(" ", "");
        if (typed.contains(",")) {
            typed = typed.replace(".", "")
                    .replace(',', '.');
        }
        if (!typed.matches("\\d{1,10}(\\.\\d{1,2})?")) {
            return null;
        }
        return new BigDecimal(typed).movePointRight(2)
                .setScale(0, RoundingMode.UNNECESSARY)
                .longValueExact();
    }
}

package br.com.wdc.petshop.presentation.presenter.restricted.settings;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.function.UnaryOperator;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.commons.function.ThrowingSupplier;
import br.com.wdc.petshop.api.unit.UnitGet;
import br.com.wdc.petshop.api.unit.UnitStructs.DayHours;
import br.com.wdc.petshop.api.unit.UnitStructs.UnitDetail;
import br.com.wdc.petshop.api.unit.UnitStructs.UnitFields;
import br.com.wdc.petshop.api.unit.UnitUpdate;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.IsoTimes;
import br.com.wdc.petshop.presentation.presenter.restricted.settings.HoursSectionScope.DayRow;

/**
 * The store's hours and holidays. A day closed keeps what was typed for it, should it open again; a save writes every
 * field, the name and goal as they stand.
 */
final class HoursSectionPresenter extends SettingsSectionPresenter<HoursSectionScope, UnitDetail> {

    private static final String TIME = "([01]\\d|2[0-3]):[0-5]\\d";



    HoursSectionPresenter(SettingsPresenter owner) {
        this(owner, new HoursSectionScope());
    }

    private HoursSectionPresenter(SettingsPresenter owner, HoursSectionScope s) {
        super(owner, s, new SectionState(s.loading, s.ready, s.error, s.onRetry, s.message, s.messageIsError,
                s.saving));
        s.onSyncOpen.bind(this::onSyncOpen);
        s.onSyncStart.bind(this::onSyncStart);
        s.onSyncEnd.bind(this::onSyncEnd);
        s.onToggleHoliday.bind(this::onToggleHoliday);
        s.onSave.bind(this::onSave);
    }

    private void onSyncOpen(Integer weekday, Integer on) {
        change(weekday, day -> new DayRow(day.weekday, on != null && on == 1,
                day.start, day.end), false);
    }

    private void onSyncStart(Integer weekday, String time) {
        change(weekday, day -> new DayRow(day.weekday, day.open, time == null
                ? "" : time, day.end), true);
    }

    private void onSyncEnd(Integer weekday, String time) {
        change(weekday, day -> new DayRow(day.weekday, day.open, day.start,
                time == null ? "" : time), true);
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
        this.scope.days.set(data.hours()
                .stream()
                .map(day -> new DayRow(day.weekday(), day.opensAt() != null, day.opensAt() != null ? day.opensAt()
                        : "08:00", day.closesAt() != null ? day.closesAt() : "18:00"))
                .toList());
        this.scope.holidays.set(List.copyOf(new TreeSet<>(data.holidays())));
    }

    /** A weekday changed: what is typed, silently (the view has it); a day opened or closed, for the view to draw. */
    private void change(Integer weekday, UnaryOperator<DayRow> how, boolean silently) {
        var days = new ArrayList<>(this.scope.days.get());
        var found = false;
        for (var i = 0; i < days.size(); i++) {
            if (days.get(i).weekday.equals(weekday)) {
                days.set(i, how.apply(days.get(i)));
                found = true;
            }
        }
        if (!found) {
            return;
        }
        var list = List.copyOf(days);
        if (silently) {
            this.scope.days.setSilently(list);
        } else {
            this.scope.days.set(list);
        }
    }

    private void onToggleHoliday(String text) {
        // a real day, never 2026-13-45
        var day = IsoTimes.day(text);
        if (day == null) {
            return;
        }
        var holidays = new TreeSet<>(this.scope.holidays.get());
        if (!holidays.remove(day.toString())) {
            holidays.add(day.toString());
        }
        this.scope.holidays.set(List.copyOf(holidays));
    }

    private void onSave() {
        var unit = this.owner.unit();
        if (unit == null) {
            return;
        }
        var hours = new ArrayList<DayHours>();
        for (var day : this.scope.days.get()) {
            if (!Boolean.TRUE.equals(day.open)) {
                hours.add(new DayHours(day.weekday, null, null));
                continue;
            }
            if (day.start == null || day.end == null || !day.start.matches(TIME) || !day.end.matches(TIME) || day.start
                    .compareTo(day.end) >= 0) {
                say(Messages.settingsHoursInvalid(weekdayOf(day.weekday)), true);
                return;
            }
            hours.add(new DayHours(day.weekday, day.start, day.end));
        }
        UnitDetail saved;
        saving(true);
        try {
            saved = this.app.actions()
                    .run(new UnitUpdate().withUnitId(unit.id())
                            .withFields(new UnitFields(unit.name(), unit.monthlyGoal(), hours, this.scope.holidays
                                    .get())))
                    .unit();
        } catch (ApiException refused) {
            refused(refused);
            return;
        } finally {
            saving(false);
        }
        fill(saved);
        say(Messages.settingsHoursSaved(), false);
    }

    /** A weekday's name: 0 is Sunday. */
    static Message weekdayOf(int weekday) {
        return switch (weekday) {
        case 1 -> Messages.settingsHoursWeekdaysD1();
        case 2 -> Messages.settingsHoursWeekdaysD2();
        case 3 -> Messages.settingsHoursWeekdaysD3();
        case 4 -> Messages.settingsHoursWeekdaysD4();
        case 5 -> Messages.settingsHoursWeekdaysD5();
        case 6 -> Messages.settingsHoursWeekdaysD6();
        default -> Messages.settingsHoursWeekdaysD0();
        };
    }
}

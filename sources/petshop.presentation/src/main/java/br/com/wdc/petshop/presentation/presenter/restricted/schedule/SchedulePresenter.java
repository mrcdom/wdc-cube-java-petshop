package br.com.wdc.petshop.presentation.presenter.restricted.schedule;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.ActionRunner;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.api.service.ServiceCategoryQuery;
import br.com.wdc.petshop.api.service.ServiceStructs.CategoryRow;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceCategory;
import br.com.wdc.petshop.api.user.UserQuery;
import br.com.wdc.petshop.api.user.UserQuery.UserRow;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.api.visit.OpeningHoursQuery;
import br.com.wdc.petshop.api.visit.OpeningHoursQuery.OpeningDay;
import br.com.wdc.petshop.api.visit.VisitEventCreate;
import br.com.wdc.petshop.api.visit.VisitQuery;
import br.com.wdc.petshop.api.visit.VisitStructs;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitChanges;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitEventFields;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitStatus;
import br.com.wdc.petshop.api.visit.VisitUpdate;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.ScheduleBoard.Loaded;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.ScheduleBoard.Me;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.ScheduleBoard.Query;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.newvisit.ScheduleNewKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.visit.ScheduleVisitKeys;

/**
 * The schedule of the unit being worked in: a day or a week, the filters in the address; the cards dragged to another
 * time or professional (the server checks the time, and a refusal says why and leaves the card where it was), their
 * statuses moved from their menu; the reminders. The staff and the kinds are read once; the visits, the reminders and
 * the days' hours on each change of what is shown. The dialogs over it (a new booking, a visit) tell it of a change.
 */
public class SchedulePresenter extends AbstractCubePresenter<PetshopApplication, ScheduleScope> {

    private RestrictedPresenter shell;

    /** The staff and the kinds, once they come. */
    private List<UserRow> users;

    private List<CategoryRow> categories;

    /** The data at hand. */
    private Loaded data;

    /** What the last load asked (rule 17: passing through is not reloading). */
    private final Prop<Query> requested = state("requested");

    private record Fetched(Query query, List<UserRow> users, List<CategoryRow> categories, List<VisitRow> visits,
            List<VisitRow> reminders, List<OpeningDay> hours) {
    }

    private final Delivery<Fetched> load = this.<Fetched>delivery(this::loaded, this::loadFailed);

    public SchedulePresenter(PetshopApplication app) {
        super(app, new ScheduleScope());
        var s = this.scope;
        s.onPickDate.bind(this::onPickDate);
        s.onShift.bind(this::onShift);
        s.onToday.bind(this::onToday);
        s.onPickView.bind(this::onPickView);
        s.onPickProfessional.bind(this::onPickProfessional);
        s.onPickKind.bind(this::onPickKind);
        s.onNew.bind(this::onNew);
        s.onRefresh.bind(this::onRefresh);
        s.onToggleReminders.bind(this::onToggleReminders);
        s.onOpen.bind(this::onOpen);
        s.onAdvance.bind(this::onAdvance);
        s.onDrop.bind(this::onDrop);
        s.onDismissNotice.bind(this::onDismissNotice);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new ScheduleKeys(this.app, intent);
        this.shell = keys.shell();
        if (!this.shell.allowEntry(Section.SCHEDULE, intent)) {
            return false;
        }
        var s = this.scope;
        if (initialization) {
            var profile = this.app.getProfile();
            var role = profile == null ? null : profile.profile();
            s.canCreate.set(role != null && VisitStructs.BOOKERS.contains(role));
            s.canFilterProfessional.set(role != Profile.GROOMER);
        }
        // today is read on every pass: after midnight, the screen follows the new day on its next trip
        var today = this.app.today();
        s.today.set(today);
        var date = keys.date();
        s.date.set(today.equals(date) ? null : date);
        s.view.set(keys.view());
        s.professional.set(keys.professional());
        s.kind.set(keys.kind());
        keys.showInParent(s);
        if (!deepest) {
            keys.withOwner(this);
        }
        ensureLoaded();
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        var s = this.scope;
        new ScheduleKeys(this.app, intent).withDate(s.date.get())
                .withView(s.view.get())
                .withProfessional(s.professional.get())
                .withKind(s.kind.get());
    }

    /** A dialog changed the visits: what is shown is read again. */
    public void refresh() {
        start(queryOf());
    }

    /** The unit being worked in. */
    public Long unitId() {
        return this.shell == null ? null : this.shell.unitId();
    }

    /** The day shown: a new booking's first suggestion. */
    public LocalDate shownDate() {
        var date = this.scope.date.get();
        return date != null ? date : this.app.today();
    }

    /** Shows a day (a booking's): the address follows when the dialog over it closes. */
    public void showDay(LocalDate day) {
        this.scope.date.set(day.equals(this.scope.today.get()) ? null : day);
    }

    /** The visit at hand, when it is on the screen: its dialog shows it before it comes. */
    public VisitRow visitInHand(Long visitId) {
        if (this.data == null) {
            return null;
        }
        return java.util.stream.Stream.concat(this.data.visits()
                .stream(),
                this.data.reminders()
                        .stream())
                .filter(visit -> visit.id()
                        .equals(visitId))
                .findFirst()
                .orElse(null);
    }

    // :: Events

    private void onRefresh() {
        refresh();
    }

    private void onPickDate(LocalDate date) {
        if (date != null) {
            this.scope.date.set(date.equals(this.scope.today.get()) ? null : date);
            ensureLoaded();
        }
    }

    private void onShift(Integer direction) {
        if (direction == null || direction == 0) {
            return;
        }
        var step = this.scope.view.get()
                .days();
        var next = shownDate().plusDays((long) Integer.signum(direction) * step);
        this.scope.date.set(next.equals(this.scope.today.get()) ? null : next);
        ensureLoaded();
    }

    private void onToday() {
        this.scope.date.set(null);
        ensureLoaded();
    }

    private void onPickView(ScheduleSpan view) {
        if (view != null && view != this.scope.view.get()) {
            this.scope.view.set(view);
            ensureLoaded();
        }
    }

    private void onPickProfessional(Long professionalId) {
        var chosen = professionalId != null && professionalId > 0 ? professionalId : null;
        if (!Objects.equals(chosen, this.scope.professional.get())) {
            this.scope.professional.set(chosen);
            ensureLoaded();
        }
    }

    private void onPickKind(ServiceCategory kind) {
        var chosen = kind;
        if (!Objects.equals(chosen, this.scope.kind.get())) {
            this.scope.kind.set(chosen);
            ensureLoaded();
        }
    }

    private void onNew() {
        if (Boolean.TRUE.equals(this.scope.canCreate.get())) {
            new ScheduleNewKeys(this.app).flip();
        }
    }

    private void onToggleReminders() {
        this.scope.remindersOpen.set(!Boolean.TRUE.equals(this.scope.remindersOpen.get()));
    }

    private void onDismissNotice() {
        this.scope.noticeTitle.set(null);
        this.scope.notice.set(null);
    }

    private void onOpen(Long visitId) {
        var visit = visitInHand(visitId);
        if (visit != null) {
            new ScheduleVisitKeys(this.app).withVisit(visitId)
                    .withRow(visit)
                    .flip();
        }
    }

    /** Moves the visit's status; a refusal says why, and the schedule is read again. */
    private void onAdvance(Long visitId, VisitStatus status) {
        var visit = visitInHand(visitId);
        if (visit == null || status == null || !visit.status()
                .next()
                .contains(status)) {
            return;
        }
        try {
            replace(this.app.actions()
                    .run(new VisitEventCreate()
                            .withVisitId(visitId)
                            .withEvent(new VisitEventFields(status, "")))
                    .visit());
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            notice(Messages.scheduleStatusFailed(), ApiErrorMessages.of(refused));
            refresh();
        }
    }

    /**
     * A card dropped on a column: the visit moves to the time dropped at (snapped to the grid), and to the column's
     * professional in the day view. A refusal (the time is taken, outside the hours) says why; the card stays.
     */
    private void onDrop(Long visitId, String columnId, Integer minute) {
        if (this.data == null || minute == null || columnId == null) {
            return;
        }
        var visit = this.data.visits()
                .stream()
                .filter(each -> each.id()
                        .equals(visitId))
                .findFirst()
                .orElse(null);
        var column = this.scope.columns.get()
                .stream()
                .filter(each -> each.id.equals(columnId))
                .findFirst()
                .orElse(null);
        if (visit == null || column == null || Boolean.TRUE.equals(column.closed) || !Boolean.TRUE.equals(
                this.scope.canCreate.get()) || !visit.status()
                        .movable()) {
            return;
        }
        var start = ScheduleBoard.droppedStart(visit, LocalDate.parse(column.day), minute, column.professionalId);
        if (start == null) {
            return;
        }
        try {
            replace(this.app.actions()
                    .run(new VisitUpdate()
                            .withVisitId(visitId)
                            .withChanges(new VisitChanges(start.toString(), column.professionalId, List.of(), null)))
                    .visit());
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            notice(Messages.scheduleMoveFailed(), ApiErrorMessages.of(refused));
        }
    }

    private void notice(Message title, Message reason) {
        this.scope.noticeTitle.set(title);
        this.scope.notice.set(reason);
    }

    // :: Loading

    private Query queryOf() {
        var s = this.scope;
        var days = ScheduleBoard.daysOf(shownDate(), s.view.get());
        var unitId = unitId();
        return new Query(unitId == null ? 0 : unitId, days.get(0), days.get(days.size() - 1), Boolean.TRUE.equals(
                s.canFilterProfessional.get()) ? s.professional.get() : null, s.kind.get(), s.today.get());
    }

    /** Loads what is shown, unless it is what the last load asked. */
    private void ensureLoaded() {
        var query = queryOf();
        if (!query.equals(this.requested.get())) {
            start(query);
        }
    }

    private void start(Query query) {
        if (query.unitId() == 0) {
            return;
        }
        this.requested.set(query);
        this.scope.loading.set(true);
        var knownUsers = this.users;
        var knownCategories = this.categories;
        this.load.start(() -> fetch(query, knownUsers, knownCategories));
    }

    /**
     * The last day the visits' query reaches so that it brings the reminders too (today's and tomorrow's, of every
     * professional and kind): with no filter and today among the days shown, the later of the last day shown and
     * tomorrow, within a query's days; {@code null} when the reminders are asked apart.
     */
    private static LocalDate reminderReach(Query query) {
        var today = query.today();
        var tomorrow = today.plusDays(1);
        var reach = query.to()
                .isBefore(tomorrow) ? tomorrow : query.to();
        if (query.professionalId() != null || query.kind() != null || today.isBefore(query.from()) || today.isAfter(
                query.to()) || ChronoUnit.DAYS.between(query.from(), reach) + 1 > VisitStructs.MAX_VISIT_DAYS) {
            return null;
        }
        return reach;
    }

    /** The reminders among the visits read: still to confirm, today's and tomorrow's. */
    private static List<VisitRow> remindersIn(Query query, List<VisitRow> read) {
        var today = query.today();
        var tomorrow = today.plusDays(1);
        return read.stream()
                .filter(visit -> visit.status() == VisitStatus.SCHEDULED && !dayOf(visit).isBefore(today) && !dayOf(
                        visit).isAfter(tomorrow))
                .toList();
    }

    /** The reminders asked apart. */
    private static List<VisitRow> remindersApart(Query query, ActionRunner actions) {
        return actions.run(new VisitQuery()
                .withUnitId(query.unitId())
                .withFrom(query.today()
                        .toString())
                .withTo(query.today()
                        .plusDays(1)
                        .toString())
                .withStatuses(List.of(VisitStatus.SCHEDULED)))
                .visits();
    }

    private static LocalDate dayOf(VisitRow visit) {
        return LocalDate.parse(visit.start()
                .substring(0, 10));
    }

    /** The visits, the reminders (still to confirm, today and tomorrow), the hours; the staff and kinds once. */
    private Fetched fetch(Query query, List<UserRow> knownUsers, List<CategoryRow> knownCategories) {
        var actions = this.app.actions();
        var staff = knownUsers != null ? knownUsers
                : actions.run(new UserQuery())
                        .users();
        var kinds = knownCategories != null ? knownCategories
                : actions.run(new ServiceCategoryQuery())
                        .categories();
        // with the reminders in reach (no filter, today shown), one query to tomorrow brings both: the days shown and
        // the visits still to confirm; otherwise the reminders are asked apart
        var reach = reminderReach(query);
        var read = actions.run(new VisitQuery()
                .withUnitId(query.unitId())
                .withFrom(query.from()
                        .toString())
                .withTo((reach == null ? query.to() : reach).toString())
                .withProfessionalId(query.professionalId())
                .withCategory(query.kind()))
                .visits();
        var visits = reach == null ? read
                : read.stream()
                        .filter(visit -> !dayOf(visit).isAfter(query.to()))
                        .toList();
        var reminders = reach == null ? remindersApart(query, actions) : remindersIn(query, read);
        var hours = actions.run(new OpeningHoursQuery()
                .withUnitId(query.unitId())
                .withFrom(query.from()
                        .toString())
                .withTo(query.to()
                        .toString()))
                .days();
        return new Fetched(query, staff, kinds, visits, reminders, hours);
    }

    private void loaded(Fetched fetched) {
        this.users = fetched.users();
        this.categories = fetched.categories();
        this.data = new Loaded(fetched.query(), fetched.visits(), fetched.reminders(), fetched.hours());
        this.scope.loading.set(false);
        this.scope.error.clear();
        show();
    }

    private void loadFailed(Exception caught) {
        this.requested.set(this.data == null ? null : this.data.query());
        this.scope.loading.set(false);
        this.scope.error.set(1, caught instanceof ApiException refused ? ApiErrorMessages.of(refused)
                : Messages.scheduleLoadFailed());
    }

    /** A visit changed: the data at hand takes it, and the grid is drawn again. */
    private void replace(VisitRow visit) {
        if (this.data != null) {
            this.data = this.data.with(visit);
            show();
        }
    }

    /** The grid with the data at hand. */
    private void show() {
        var shown = this.data;
        if (shown == null) {
            return;
        }
        var s = this.scope;
        var profile = this.app.getProfile();
        var me = new Me(profile == null ? null : profile.id(), profile == null ? null : profile.profile(), this.app
                .language());
        var canMove = Boolean.TRUE.equals(s.canCreate.get());
        var pictures = this.app.pictures();
        var board = ScheduleBoard.boardOf(shown, s.view.get(), this.users, me, visit -> ScheduleBoard.cardOf(visit,
                pictures.pet(visit.petId(), null, null), canMove));
        s.dayStart.set(board.dayStart());
        s.dayEnd.set(board.dayEnd());
        s.total.set(board.total());
        s.cancelled.set(board.cancelled());
        s.columns.set(board.columns());
        s.lodging.set(board.lodging());
        s.reminders.set(board.reminders());
        s.professionals.set(ScheduleBoard.professionalsOf(this.users, shown.query()
                .unitId(), this.app.language()));
        s.kinds.set(ScheduleBoard.kindsOf(this.categories));
    }
}

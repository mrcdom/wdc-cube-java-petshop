package br.com.wdc.petshop.presentation.presenter.restricted.schedule;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;

/**
 * The section {@code schedule}: the day it shows (none: today), the view (day or week), the professional and the
 * kind of service it filters by; and the schedule itself, the owner its dialogs tell of a change.
 */
public class ScheduleKeys extends RestrictedKeys {

    public static final String PREFIX = "ag";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("schedule", SchedulePresenter::new);

    /** The views: a column per professional on a day, or a column per day of a week. */
    public static final List<String> VIEWS = List.of("day", "week");

    /** The kinds: the services' categories. */
    public static final List<String> KINDS = List.of("BATH", "GROOMING", "BATH_GROOMING", "BEAUTY_CARE",
            "CONSULTATION", "VACCINATION", "BOARDING");

    private static final class P {
        static final String DATE = PREFIX + "-date";
        static final String VIEW = PREFIX + "-view";
        static final String PROFESSIONAL = PREFIX + "-professional";
        static final String KIND = PREFIX + "-kind";
    }

    private static final class A {
        /** The schedule, the owner its dialogs tell of a change. */
        static final String OWNER = PREFIX + "-owner";
    }

    public ScheduleKeys(PetshopApplication app) {
        this(app, null);
    }

    public ScheduleKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    protected ScheduleKeys(PetshopApplication app, CubeIntent intent, CubePlace place) {
        super(app, intent, place);
    }

    /** The day shown, YYYY-MM-DD; {@code null}: today. */
    public String date() {
        return dayOf(intent().getParameterAsString(P.DATE, null));
    }

    public ScheduleKeys withDate(String date) {
        intent().setParameter(P.DATE, dayOf(date));
        return this;
    }

    /** One of {@link #VIEWS}; the first, the default, stays out of the address. */
    public String view() {
        var view = intent().getParameterAsString(P.VIEW, null);
        return view != null && VIEWS.contains(view) ? view : VIEWS.get(0);
    }

    public ScheduleKeys withView(String view) {
        intent().setParameter(P.VIEW, view != null && VIEWS.contains(view) && !VIEWS.get(0)
                .equals(view) ? view : null);
        return this;
    }

    /** A positive user id; {@code null}: every professional. */
    public Long professional() {
        var id = intent().getParameterAsLong(P.PROFESSIONAL, null);
        return id != null && id > 0 ? id : null;
    }

    public ScheduleKeys withProfessional(Long professional) {
        intent().setParameter(P.PROFESSIONAL, professional != null && professional > 0 ? professional : null);
        return this;
    }

    /** One of {@link #KINDS}; {@code null}: every kind. */
    public String kind() {
        var kind = intent().getParameterAsString(P.KIND, null);
        return kindOf(kind);
    }

    public ScheduleKeys withKind(String kind) {
        intent().setParameter(P.KIND, kindOf(kind));
        return this;
    }

    /** The schedule, owner of the dialogs below it, while it is on the path. */
    public SchedulePresenter owner() {
        return (SchedulePresenter) intent().getAttribute(A.OWNER);
    }

    public ScheduleKeys withOwner(SchedulePresenter owner) {
        intent().setAttribute(A.OWNER, owner);
        return this;
    }

    /** One of {@link #KINDS}; {@code null} when it is none. */
    public static String kindOf(String text) {
        return text != null && KINDS.contains(text) ? text : null;
    }

    /** A day, YYYY-MM-DD; {@code null} when it is none. */
    public static String dayOf(String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text)
                    .toString();
        } catch (DateTimeParseException wrong) {
            return null;
        }
    }
}

package br.com.wdc.petshop.presentation.presenter.restricted.schedule.visit;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.ScheduleKeys;

/** A visit, in a dialog over the schedule: the visit, and its row at hand (the card clicked), which shows at once. */
public class ScheduleVisitKeys extends ScheduleKeys {

    public static final String PREFIX = "at";

    public static final CubePlace PLACE = ScheduleKeys.PLACE.child("schedule-visit", ScheduleVisitPresenter::new);

    private static final class P {
        static final String VISIT = PREFIX + "-visit";
    }

    private static final class A {
        /** The visit's row at hand: from a pasted link, the dialog reads it. */
        static final String ROW = PREFIX + "-row";
    }

    public ScheduleVisitKeys(PetshopApplication app) {
        this(app, null);
    }

    public ScheduleVisitKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    /** A positive visit id; {@code null}: none. */
    public Long visit() {
        var id = intent().getParameterAsLong(P.VISIT, null);
        return id != null && id > 0 ? id : null;
    }

    public ScheduleVisitKeys withVisit(Long visit) {
        intent().setParameter(P.VISIT, visit);
        return this;
    }

    /** The visit's row whoever opened the dialog had. */
    public VisitRow row() {
        return intent().getAttribute(A.ROW) instanceof VisitRow row ? row : null;
    }

    public ScheduleVisitKeys withRow(VisitRow row) {
        intent().setAttribute(A.ROW, row);
        return this;
    }
}

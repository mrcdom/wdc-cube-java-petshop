package br.com.wdc.petshop.presentation.presenter.restricted.dashboard;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;

/** Today's visits: how they stand, the professionals' occupancy, and the next ones. */
public class ScheduleCardScope extends Scope {

    public static final String CLASS_ID = "e08866c01890";

    /** First and last in the stack: the one does not move up, the other down. */
    public final Prop<Boolean> first = prop("first", false);

    public final Prop<Boolean> last = prop("last", false);

    /** Waiting for the dashboard's figures. */
    public final Prop<Boolean> loading = prop("loading", true);

    public final Event onMoveUp = event(1);

    public final Event onMoveDown = event(2);

    public final Event onRemove = event(3);

    public final Prop<LocalDate> today = prop("today");

    public final Prop<Long> total = prop("total", 0L);

    public final Prop<Long> done = prop("done", 0L);

    public final Prop<Long> inProgress = prop("inProgress", 0L);

    public final Prop<Long> upcoming = prop("upcoming", 0L);

    public final Prop<Long> cancelled = prop("cancelled", 0L);

    /** 0 to 1. */
    public final Prop<Double> occupancy = prop("occupancy", 0.0);

    public final Prop<List<NextVisit>> next = prop("next", List.of());

    public final Event onOpenSchedule = event(4);

    public final EventOf<Long> onOpenVisit = eventOf(5, FormParam.asLong("p.visitId"));

    /** A next visit */
    public static final class NextVisit {

        public Long id;

        /** YYYY-MM-DDTHH:MM */
        public String start;

        public String petName;

        public String customerName;

        public List<String> serviceNames;

        public String professionalName;

        /** Its kind's color */
        public String color;

        public NextVisit() {
        }

        public NextVisit(Long id, String start, String petName, String customerName, List<String> serviceNames,
                String professionalName, String color) {
            this.id = id;
            this.start = start;
            this.petName = petName;
            this.customerName = customerName;
            this.serviceNames = serviceNames;
            this.professionalName = professionalName;
            this.color = color;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof NextVisit that && Objects.equals(this.id, that.id) && Objects.equals(this.start,
                    that.start) && Objects.equals(this.petName, that.petName)
                    && Objects.equals(this.customerName,
                            that.customerName)
                    && Objects.equals(this.serviceNames,
                            that.serviceNames)
                    && Objects.equals(this.professionalName,
                            that.professionalName)
                    && Objects.equals(this.color, that.color);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.start, this.petName, this.customerName, this.serviceNames,
                    this.professionalName, this.color);
        }
    }
}

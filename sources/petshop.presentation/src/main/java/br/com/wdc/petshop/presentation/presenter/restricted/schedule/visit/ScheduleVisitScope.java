package br.com.wdc.petshop.presentation.presenter.restricted.schedule.visit;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.Download;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitStatus;
import br.com.wdc.petshop.i18n.Message;

/**
 * A visit, in a dialog over the schedule ({@link ScheduleVisitPresenter}): the pet, the services, the time, the
 * status with the ones it goes to next, the timeline, the notes. The view words the dates and the statuses.
 */
public class ScheduleVisitScope extends Scope {

    public static final String CLASS_ID = "e9e368c9ae7c";

    public final Prop<Boolean> loading = prop(false);

    /** Why the visit did not come, or a change did not go (kept: a failed navigation keeps it). */
    public final Prop<Message> failure = keptProp(null);

    public final Prop<Long> visit = prop();

    public final Prop<Long> petId = prop();

    public final Prop<String> petName = prop("");

    public final Prop<String> customerName = prop("");

    public final Prop<String> professionalName = prop("");

    public final Prop<List<String>> serviceNames = prop(List.of());

    /** YYYY-MM-DDTHH:MM; empty until the visit comes. */
    public final Prop<String> start = prop("");

    public final Prop<String> end = prop("");

    public final Prop<VisitStatus> status = prop(VisitStatus.SCHEDULED);

    public final Prop<String> color = prop("#888888");

    /** In cents. */
    public final Prop<Integer> price = prop(0);

    public final Prop<Download> picture = prop();

    /** The notes saved, and the draft as typed. */
    public final Prop<String> notes = prop("");

    public final Prop<String> notesDraft = prop("");

    public final Prop<List<TimelineItem>> timeline = prop(List.of());

    /** The statuses it goes to next. */
    public final Prop<List<VisitStatus>> steps = prop(List.of());

    /** The user moves its status and saves its notes. */
    public final Prop<Boolean> canEdit = prop(false);

    public final Prop<Boolean> saving = prop(false);

    public final Event onClose = event(1);

    public final EventOf<VisitStatus> onAdvance = eventOf(2, FormParam.asEnum("p.status", VisitStatus.class));

    public final Event onSaveNotes = event(3);

    /** The notes as typed: silent. */
    public final EventOf<String> onSyncNotes = eventOf(4, FormParam.asString("p.text"));

    public final Event onOpenPet = event(5);

    public final Event onRetry = event(6);

    /** An event of the visit's timeline, the most recent first */
    public static final class TimelineItem {

        /** The status it led to */
        public VisitStatus status;

        /** YYYY-MM-DDTHH:MM */
        public String at;

        /** Who recorded it */
        public String who;

        public String note;

        public TimelineItem() {
        }

        public TimelineItem(VisitStatus status, String at, String who, String note) {
            this.status = status;
            this.at = at;
            this.who = who;
            this.note = note;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof TimelineItem that && Objects.equals(this.status,
                    that.status) && Objects.equals(this.at, that.at) && Objects.equals(this.who,
                            that.who) && Objects.equals(this.note, that.note);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.status, this.at, this.who, this.note);
        }
    }
}

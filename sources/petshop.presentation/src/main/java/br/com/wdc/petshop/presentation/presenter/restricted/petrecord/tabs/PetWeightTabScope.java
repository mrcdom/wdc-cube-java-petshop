package br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.MarkedField;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/** The pet record's Weight tab: the weighings (the view draws their curve) and a new one. */
public class PetWeightTabScope extends Scope {

    public static final String CLASS_ID = "e6b3d1a8f027";

    /** The weighings, the oldest first. */
    public final Prop<List<WeightPoint>> points = prop("points", List.of());

    public final Prop<Boolean> readOnly = prop("readOnly", false);

    /** The new weighing's day; none for a text that is no day. */
    public final MarkedField<LocalDate, Message> newDate = markedLiveField(1, FormParam.asDate("newDate"), null);

    /** The new weighing's kilos, as typed ("12,5"). */
    public final MarkedField<String, Message> newKg = markedLiveField(2, FormParam.asString("newKg"), "");

    public final Prop<Boolean> saving = prop("saving", false);

    /** Why the last save was refused. */
    public final ErrorProp<Message> error = errorProp("error");

    /** Records the new weighing (one per day: the day's is replaced). */
    public final Event onAdd = event(3);

    /** Removes the weighing of a day. */
    public final EventOf<LocalDate> onRemove = eventOf(4, FormParam.asDate("p.date"));

    /** A weighing. */
    public static final class WeightPoint {

        /** {@code YYYY-MM-DD}. */
        public String date;

        public Integer grams;

        public WeightPoint() {
        }

        public WeightPoint(String date, Integer grams) {
            this.date = date;
            this.grams = grams;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof WeightPoint that && Objects.equals(this.date, that.date) && Objects.equals(
                    this.grams, that.grams);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.date, this.grams);
        }
    }
}

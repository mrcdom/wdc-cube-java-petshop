package br.com.wdc.petshop.presentation.presenter.restricted.reports;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/** The services' tab: the done services' revenue, and the visits per week and category. */
public class ServicesReportScope extends Scope {

    public static final String CLASS_ID = "304a4e26b3b2";

    public final Prop<Boolean> loading = prop(true);

    /** The first load came: the next ones do not take the charts away. */
    public final Prop<Boolean> ready = prop(false);

    /** Why the last load failed. */
    public final ErrorProp<Message> error = errorProp();

    public final Event onRetry = event(1);

    public final Prop<ChartNode> revenue = prop();

    /** The services' categories, in their order. */
    public final Prop<List<String>> categories = prop(List.of());

    public final Prop<List<WeekRow>> weeks = prop(List.of());

    /** A week's visits per category */
    public static final class WeekRow {

        /** Its Monday, YYYY-MM-DD */
        public String week;

        /** A category each, in the order of categories */
        public List<Long> counts;

        public WeekRow() {
        }

        public WeekRow(String week, List<Long> counts) {
            this.week = week;
            this.counts = counts;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof WeekRow that && Objects.equals(this.week, that.week)
                    && Objects.equals(this.counts, that.counts);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.week, this.counts);
        }
    }
}

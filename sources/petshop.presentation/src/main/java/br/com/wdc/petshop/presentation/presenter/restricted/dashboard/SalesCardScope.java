package br.com.wdc.petshop.presentation.presenter.restricted.dashboard;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.Download;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;

/** The revenue: today's, and the period's by day. */
public class SalesCardScope extends Scope {

    public static final String CLASS_ID = "be1a9427da3c";

    /** First and last in the stack: the one does not move up, the other down. */
    public final Prop<Boolean> first = prop(false);

    public final Prop<Boolean> last = prop(false);

    /** Waiting for the dashboard's figures. */
    public final Prop<Boolean> loading = prop(true);

    public final Event onMoveUp = event(1);

    public final Event onMoveDown = event(2);

    public final Event onRemove = event(3);

    /** Today's, in cents, the average sale, and how many. */
    public final Prop<Long> revenue = prop(0L);

    public final Prop<Long> ticket = prop(0L);

    public final Prop<Long> count = prop(0L);

    /** The period's code. */
    public final Prop<String> period = prop("30d");

    public final Prop<List<Day>> daily = prop(List.of());

    public final Event onOpenSales = event(4);

    /** A day's paid sales */
    public static final class Day {

        /** YYYY-MM-DD */
        public String date;

        /** In cents */
        public Long revenue;

        public Long count;

        public Day() {
        }

        public Day(String date, Long revenue, Long count) {
            this.date = date;
            this.revenue = revenue;
            this.count = count;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Day that && Objects.equals(this.date, that.date) && Objects.equals(this.revenue,
                    that.revenue) && Objects.equals(this.count, that.count);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.date, this.revenue, this.count);
        }
    }
}

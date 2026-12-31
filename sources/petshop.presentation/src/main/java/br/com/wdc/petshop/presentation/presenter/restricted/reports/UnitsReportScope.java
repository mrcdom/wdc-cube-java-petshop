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

/** The units' tab: the customers and the revenue per state, on the map. */
public class UnitsReportScope extends Scope {

    public static final String CLASS_ID = "f5bd5b245ac1";

    public final Prop<Boolean> loading = prop("loading", true);

    /** The first load came: the next ones do not take the charts away. */
    public final Prop<Boolean> ready = prop("ready", false);

    /** Why the last load failed. */
    public final ErrorProp<Message> error = errorProp("error");

    public final Event onRetry = event(1);

    public final Prop<List<StateRow>> states = prop("states", List.of());

    /** What the map measures (from the address). */
    public final Prop<MapMetric> metric = prop("metric", MapMetric.REVENUE);

    public final EventOf<MapMetric> onMetric = eventOf(2, FormParam.asEnum("p.metric", MapMetric.class));

    /** A state's customers and revenue */
    public static final class StateRow {

        /** Its two letters */
        public String state;

        public Long customers;

        /** In cents */
        public Long revenue;

        public StateRow() {
        }

        public StateRow(String state, Long customers, Long revenue) {
            this.state = state;
            this.customers = customers;
            this.revenue = revenue;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof StateRow that && Objects.equals(this.state, that.state)
                    && Objects.equals(this.customers, that.customers)
                    && Objects.equals(this.revenue, that.revenue);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.state, this.customers, this.revenue);
        }
    }
}

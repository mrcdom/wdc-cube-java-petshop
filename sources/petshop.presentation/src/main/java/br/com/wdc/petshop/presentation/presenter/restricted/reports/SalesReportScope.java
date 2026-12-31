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

/** The sales' tab: the revenue by unit and day, by payment method, and the sellers' ranking. */
public class SalesReportScope extends Scope {

    public static final String CLASS_ID = "2e3645e08ba9";

    public final Prop<Boolean> loading = prop("loading", true);

    /** The first load came: the next ones do not take the charts away. */
    public final Prop<Boolean> ready = prop("ready", false);

    /** Why the last load failed. */
    public final ErrorProp<Message> error = errorProp("error");

    public final Event onRetry = event(1);

    public final Prop<List<UnitSeries>> units = prop("units", List.of());

    public final Prop<List<SalesDay>> days = prop("days", List.of());

    /** The methods with revenue. */
    public final Prop<List<Slice>> methods = prop("methods", List.of());

    /** The first 10 sellers by the metric. */
    public final Prop<List<Slice>> sellers = prop("sellers", List.of());

    /** What the sellers' chart measures (from the address). */
    public final Prop<SalesMetric> metric = prop("metric", SalesMetric.REVENUE);

    /** The period's revenue, in cents. */
    public final Prop<Long> total = prop("total", 0L);

    public final EventOf<SalesMetric> onMetric = eventOf(2, FormParam.asEnum("p.metric", SalesMetric.class));

    /** A unit of the revenue by day */
    public static final class UnitSeries {

        public Long id;

        public String name;

        public UnitSeries() {
        }

        public UnitSeries(Long id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof UnitSeries that && Objects.equals(this.id, that.id)
                    && Objects.equals(this.name, that.name);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name);
        }
    }

    /** A day's paid revenue at each unit */
    public static final class SalesDay {

        /** YYYY-MM-DD */
        public String date;

        /** In cents, in the order of units */
        public List<Long> values;

        public SalesDay() {
        }

        public SalesDay(String date, List<Long> values) {
            this.date = date;
            this.values = values;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof SalesDay that && Objects.equals(this.date, that.date)
                    && Objects.equals(this.values, that.values);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.date, this.values);
        }
    }

    /** A payment method's or a seller's figure */
    public static final class Slice {

        /** A method's code, or a seller's name */
        public String label;

        /** In cents, or a count of sales */
        public Long value;

        public Slice() {
        }

        public Slice(String label, Long value) {
            this.label = label;
            this.value = value;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Slice that && Objects.equals(this.label, that.label)
                    && Objects.equals(this.value, that.value);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.label, this.value);
        }
    }
}

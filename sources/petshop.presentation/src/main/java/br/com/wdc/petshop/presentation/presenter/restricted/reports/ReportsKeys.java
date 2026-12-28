package br.com.wdc.petshop.presentation.presenter.restricted.reports;

import java.util.List;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.component.periodpicker.Period;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;

/**
 * The section {@code reports}: the tab and the period, the owner's; each tab's own (the sellers' metric, the map's,
 * the basket's center product), written only by the tab while it is the one on show.
 */
public class ReportsKeys extends RestrictedKeys {

    public static final String PREFIX = "re";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("reports", ReportsPresenter::new);

    /** The tabs, in the bar's order; the first is the default. */
    public static final List<String> TABS = List.of("sales", "units", "services", "pets", "catalog", "top", "stock",
            "referrals", "basket");

    /** The period when none is asked. */
    public static final Period DEFAULT_PERIOD = Period.DAYS30;

    /** The sellers' metric, and the map's: the first is the default. */
    public static final List<String> SALES_METRICS = List.of("revenue", "sales");

    public static final List<String> MAP_METRICS = List.of("revenue", "customers");

    private static final class P {
        static final String TAB = PREFIX + "-tab";
        static final String PERIOD = PREFIX + "-period";
        static final String METRIC = PREFIX + "-metric";
        static final String MAP_METRIC = PREFIX + "-map";
        static final String PRODUCT = PREFIX + "-product";
    }

    public ReportsKeys(PetshopApplication app) {
        this(app, null);
    }

    public ReportsKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    public String tab() {
        return choice(intent().getParameterAsString(P.TAB, null), TABS);
    }

    public ReportsKeys withTab(String tab) {
        intent().setParameter(P.TAB, outOfDefault(tab, TABS));
        return this;
    }

    public Period period() {
        var period = Period.of(intent().getParameterAsString(P.PERIOD, null));
        return period == null ? DEFAULT_PERIOD : period;
    }

    public ReportsKeys withPeriod(Period period) {
        intent().setParameter(P.PERIOD, period == null || period == DEFAULT_PERIOD ? null : period.code());
        return this;
    }

    public String metric() {
        return choice(intent().getParameterAsString(P.METRIC, null), SALES_METRICS);
    }

    public ReportsKeys withMetric(String metric) {
        intent().setParameter(P.METRIC, outOfDefault(metric, SALES_METRICS));
        return this;
    }

    public String mapMetric() {
        return choice(intent().getParameterAsString(P.MAP_METRIC, null), MAP_METRICS);
    }

    public ReportsKeys withMapMetric(String metric) {
        intent().setParameter(P.MAP_METRIC, outOfDefault(metric, MAP_METRICS));
        return this;
    }

    /** The basket's center product; {@code null}: the best seller. */
    public Long product() {
        var id = intent().getParameterAsLong(P.PRODUCT, null);
        return id != null && id > 0 ? id : null;
    }

    public ReportsKeys withProduct(Long product) {
        intent().setParameter(P.PRODUCT, product != null && product > 0 ? product : null);
        return this;
    }

    /** One of {@code choices}; the first when it is none. */
    static String choice(String text, List<String> choices) {
        return text != null && choices.contains(text) ? text : choices.get(0);
    }

    private static String outOfDefault(String text, List<String> choices) {
        return text != null && choices.contains(text) && !choices.get(0)
                .equals(text) ? text : null;
    }
}

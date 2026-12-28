package br.com.wdc.petshop.presentation.presenter.restricted.reports;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.Coded;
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

    /** The period when none is asked. */
    public static final Period DEFAULT_PERIOD = Period.DAYS30;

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

    /** The tab on show; the first when the address names none. */
    public ReportTab tab() {
        return Coded.of(ReportTab.class, intent().getParameterAsString(P.TAB, null), ReportTab.SALES);
    }

    public ReportsKeys withTab(ReportTab tab) {
        intent().setParameter(P.TAB, Coded.inAddress(tab, ReportTab.SALES));
        return this;
    }

    public Period period() {
        return Coded.of(Period.class, intent().getParameterAsString(P.PERIOD, null), DEFAULT_PERIOD);
    }

    public ReportsKeys withPeriod(Period period) {
        intent().setParameter(P.PERIOD, Coded.inAddress(period, DEFAULT_PERIOD));
        return this;
    }

    /** What the sellers' chart measures; the revenue when the address names none. */
    public SalesMetric metric() {
        return Coded.of(SalesMetric.class, intent().getParameterAsString(P.METRIC, null), SalesMetric.REVENUE);
    }

    public ReportsKeys withMetric(SalesMetric metric) {
        intent().setParameter(P.METRIC, Coded.inAddress(metric, SalesMetric.REVENUE));
        return this;
    }

    /** What the map measures; the revenue when the address names none. */
    public MapMetric mapMetric() {
        return Coded.of(MapMetric.class, intent().getParameterAsString(P.MAP_METRIC, null), MapMetric.REVENUE);
    }

    public ReportsKeys withMapMetric(MapMetric metric) {
        intent().setParameter(P.MAP_METRIC, Coded.inAddress(metric, MapMetric.REVENUE));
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

}

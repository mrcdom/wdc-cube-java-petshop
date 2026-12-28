package br.com.wdc.petshop.presentation.component.periodpicker;

import br.com.wdc.framework.commons.lang.Coded;
import br.com.wdc.petshop.api.report.ReportStructs.ReportPeriod;
import br.com.wdc.petshop.api.sale.SaleStructs.SalePeriod;

/**
 * The periods a report, the dashboard, the sales and the cash register read, from today back: the code travels in the
 * address, the constant of the same name in the actions ({@link #report()}, {@link #sale()}), and the view words it
 * from the catalog ({@code components.period.<name>}, the name's camelCase).
 */
public enum Period implements Coded {

    /** Today. */
    TODAY("today"),

    /** The last 7 days, today included. */
    DAYS7("7d"),

    /** The last 30 days, today included. */
    DAYS30("30d"),

    /** The month so far. */
    MONTH("month"),

    /** The last 90 days, today included. */
    DAYS90("90d"),

    /** The last 6 months, today included. */
    MONTHS6("6m");

    private final String code;

    Period(String code) {
        this.code = code;
    }

    @Override
    public String code() {
        return this.code;
    }

    /** As a report asks for it. */
    public ReportPeriod report() {
        return ReportPeriod.valueOf(name());
    }

    /** As a list of sales asks for it. */
    public SalePeriod sale() {
        return SalePeriod.valueOf(name());
    }
}

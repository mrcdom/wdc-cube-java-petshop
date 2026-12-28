package br.com.wdc.petshop.presentation.presenter.restricted.dashboard;

import br.com.wdc.petshop.presentation.Coded;

/** The dashboard's cards, in their default order. */
public enum DashboardCardKind implements Coded {

    /** The day's visits. */
    SCHEDULE("schedule"),

    /** The period's sales. */
    SALES("sales"),

    /** The month's goal. */
    GOALS("goals"),

    /** The campaigns. */
    CAMPAIGNS("campaigns"),

    /** The best sellers. */
    PRODUCTS("products"),

    /** The stock alerts. */
    ALERTS("alerts");

    private final String code;

    DashboardCardKind(String code) {
        this.code = code;
    }

    @Override
    public String code() {
        return this.code;
    }
}

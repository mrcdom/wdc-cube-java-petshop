package br.com.wdc.petshop.presentation.component.periodpicker;

/**
 * The periods a report, the dashboard, the sales and the cash register read (the same as the actions'): the code
 * travels in the address and the actions, the view words it from the catalog ({@code components.period.<name>}, the
 * code's camelCase name).
 */
public enum Period {
    TODAY("today"),
    DAYS7("7d"),
    DAYS30("30d"),
    MONTH("month"),
    DAYS90("90d"),
    MONTHS6("6m");

    private final String code;

    Period(String code) {
        this.code = code;
    }

    /** As the address and the actions say it. */
    public String code() {
        return this.code;
    }

    /** The period of {@code code}; {@code null} for none. */
    public static Period of(String code) {
        for (var period : values()) {
            if (period.code.equals(code)) {
                return period;
            }
        }
        return null;
    }
}

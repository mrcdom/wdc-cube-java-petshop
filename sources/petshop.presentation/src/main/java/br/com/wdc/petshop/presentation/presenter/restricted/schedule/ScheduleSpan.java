package br.com.wdc.petshop.presentation.presenter.restricted.schedule;

import br.com.wdc.petshop.presentation.Coded;

/** The days the schedule shows; the first, the default, stays out of the address. */
public enum ScheduleSpan implements Coded {

    /** One day, a column per professional. */
    DAY("day", 1),

    /** Seven days, a column per day. */
    WEEK("week", 7);

    private final String code;

    private final int days;

    ScheduleSpan(String code, int days) {
        this.code = code;
        this.days = days;
    }

    /** How many days it shows: the step from one to the next. */
    public int days() {
        return this.days;
    }

    @Override
    public String code() {
        return this.code;
    }
}

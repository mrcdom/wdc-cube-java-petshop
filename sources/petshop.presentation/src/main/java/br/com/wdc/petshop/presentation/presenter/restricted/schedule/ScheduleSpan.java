package br.com.wdc.petshop.presentation.presenter.restricted.schedule;

/** The days the schedule shows; the first, the default, stays out of the address. */
public enum ScheduleSpan {

    /** One day, a column per professional. */
    DAY(1),

    /** Seven days, a column per day. */
    WEEK(7);

    private final int days;

    ScheduleSpan(int days) {
        this.days = days;
    }

    /** How many days it shows: the step from one to the next. */
    public int days() {
        return this.days;
    }
}

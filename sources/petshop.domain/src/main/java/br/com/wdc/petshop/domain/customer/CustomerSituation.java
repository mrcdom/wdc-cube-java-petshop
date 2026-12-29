package br.com.wdc.petshop.domain.customer;

/**
 * A customer's situation on a day: derived from the balance and the last activity, never stored. A debtor when the
 * balance is negative; otherwise active when the registration or the last activity (a visit of one of their pets that
 * was not cancelled, or a paid sale, up to that day) is at most {@link #INACTIVE_AFTER_DAYS} days old; otherwise
 * inactive.
 */
public enum CustomerSituation {
    ACTIVE,
    INACTIVE,
    DEBTOR;

    /** The days without a visit or a purchase for a customer to be inactive. */
    public static final int INACTIVE_AFTER_DAYS = 90;

    /**
     * The situation from the balance and the days (counted from any fixed day) of the last activity ({@code null}:
     * none), of today and of the registration. The registration counts as activity: a new customer is active.
     */
    public static CustomerSituation of(int balance, Long lastActivityDay, long today, long registeredDay) {
        if (balance < 0) {
            return DEBTOR;
        }
        var last = Math.max(lastActivityDay == null ? Long.MIN_VALUE : lastActivityDay, registeredDay);
        return today - last <= INACTIVE_AFTER_DAYS ? ACTIVE : INACTIVE;
    }
}

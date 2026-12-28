package br.com.wdc.petshop.presentation;

/**
 * The demo's pace: how long the waits it acts out take (the card issuer authorizing a payment). A test sets it to 0,
 * and the waits pass at once; nothing but the acted waits reads it.
 */
public final class Pace {

    private static volatile double scale = 1.0;

    private Pace() {
    }

    /** {@code millis} at the demo's pace. */
    public static long millis(long millis) {
        return Math.round(millis * scale);
    }

    /** The pace: 1 the demo's, 0 no wait at all. */
    public static void set(double value) {
        scale = Math.max(0, value);
    }
}

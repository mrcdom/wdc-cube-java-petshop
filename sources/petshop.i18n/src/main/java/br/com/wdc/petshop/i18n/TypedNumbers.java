package br.com.wdc.petshop.i18n;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Numbers as a person types them, in the language's way, and as a screen writes them back: one rule for every field
 * of the pet shop (an amount, a weight, a percentage, the minutes) and for the products' spreadsheet.
 * <p>
 * The language's decimal separator ({@code ,} in pt-BR and it-IT, {@code .} in en-US) and its grouping one, by the
 * JDK's {@link DecimalFormatSymbols}:
 * <ul>
 * <li>with the decimal separator, what comes before it may be grouped by threes ({@code 1.234,56} in pt-BR,
 * {@code 1,234.56} in en-US);</li>
 * <li>without it, a well grouped number is whole ({@code 1.234} is 1234 in pt-BR); a single grouping separator that
 * groups nothing is read as the decimal one, the other convention's ({@code 12.5} is 12,5 in pt-BR, {@code 12,50} is
 * 12.50 in en-US);</li>
 * <li>a leading sign, the currency's symbol ({@code R$}) and spaces are taken; nothing else: no exponent, no
 * {@code NaN}, no letter.</li>
 * </ul>
 */
public final class TypedNumbers {

    /** The most digits a typed number has: beyond, it is no number a field takes. */
    private static final int MAX_DIGITS = 15;

    private static final Pattern DIGITS = Pattern.compile("\\d+");

    private static final Pattern PLAIN = Pattern.compile("-?\\d{1," + MAX_DIGITS + "}(\\.\\d{1," + MAX_DIGITS + "})?");

    private static final Pattern WHOLE = Pattern.compile("-?\\d{1,9}");

    private TypedNumbers() {
    }

    /** The number typed in {@code language}'s way; {@code null} when it is none. */
    public static BigDecimal of(String text, String language) {
        if (text == null) {
            return null;
        }
        var typed = text.strip()
                .replaceFirst("^(?i)r\\$", "")
                .replaceAll("[\\s\\u00A0\\u202F]", "");
        var negative = typed.startsWith("-");
        if (negative || typed.startsWith("+")) {
            typed = typed.substring(1);
        }
        var symbols = DecimalFormatSymbols.getInstance(Locale.forLanguageTag(language == null ? "" : language));
        var digits = unsigned(typed, symbols.getDecimalSeparator(), symbols.getGroupingSeparator());
        if (digits == null || digits.replace(".", "")
                .length() > MAX_DIGITS) {
            return null;
        }
        var value = new BigDecimal(digits);
        return negative ? value.negate() : value;
    }

    /**
     * The cents of an amount in reais typed in {@code language}'s way; {@code null} when it is none, negative, or has
     * more than two decimals (an amount is never rounded behind the person's back).
     */
    public static Integer cents(String text, String language) {
        var cents = centsOf(of(text, language));
        return cents == null || cents > Integer.MAX_VALUE ? null : (int) (long) cents;
    }

    /** The cents as {@link #cents}, of an amount that may go past an {@code int} (a unit's monthly goal). */
    public static Long longCents(String text, String language) {
        return centsOf(of(text, language));
    }

    /** A number as a program writes it ({@code -12.5}: a dot, no grouping), as a view's event carries it. */
    public static BigDecimal plain(String text) {
        var typed = text == null ? "" : text.strip();
        return PLAIN.matcher(typed)
                .matches() ? new BigDecimal(typed) : null;
    }

    /** The cents of an amount a program wrote ({@code 12.50}); {@code null} as {@link #cents}. */
    public static Integer plainCents(String text) {
        var cents = centsOf(plain(text));
        return cents == null || cents > Integer.MAX_VALUE ? null : (int) (long) cents;
    }

    /** A whole number typed, from {@code min} to {@code max}; {@code null} when it is none of them. */
    public static Integer whole(String text, int min, int max) {
        var typed = text == null ? "" : text.strip();
        if (!WHOLE.matcher(typed)
                .matches()) {
            return null;
        }
        var value = Integer.parseInt(typed);
        return value >= min && value <= max ? value : null;
    }

    /** An amount for a field to show and the person to edit, in {@code language}'s way, not grouped: {@code 12,50}. */
    public static String reais(long cents, String language) {
        var symbols = DecimalFormatSymbols.getInstance(Locale.forLanguageTag(language == null ? "" : language));
        return BigDecimal.valueOf(cents, 2)
                .toPlainString()
                .replace('.', symbols.getDecimalSeparator());
    }

    private static Long centsOf(BigDecimal value) {
        if (value == null || value.signum() < 0 || value.stripTrailingZeros()
                .scale() > 2) {
            return null;
        }
        try {
            return value.movePointRight(2)
                    .setScale(0, RoundingMode.UNNECESSARY)
                    .longValueExact();
        } catch (ArithmeticException _) {
            return null;
        }
    }

    /** The number without its sign as {@link BigDecimal} reads it ({@code 1234.56}); {@code null} when it is none. */
    private static String unsigned(String typed, char decimal, char grouping) {
        var point = typed.indexOf(decimal);
        return point >= 0 ? withDecimal(typed, point, decimal, grouping) : withoutDecimal(typed, grouping);
    }

    /** A number with the language's decimal separator at {@code point}: only one, the part before it maybe grouped. */
    private static String withDecimal(String typed, int point, char decimal, char grouping) {
        if (typed.indexOf(decimal, point + 1) >= 0) {
            return null;
        }
        var whole = grouped(typed.substring(0, point), grouping);
        var fraction = typed.substring(point + 1);
        if (whole == null || !fraction.isEmpty() && !DIGITS.matcher(fraction)
                .matches() || whole.isEmpty() && fraction.isEmpty()) {
            return null;
        }
        return (whole.isEmpty() ? "0" : whole) + (fraction.isEmpty() ? "" : "." + fraction);
    }

    /**
     * A number without the language's decimal separator: whole when well grouped; a single separator that groups
     * nothing is the other convention's decimal one.
     */
    private static String withoutDecimal(String typed, char grouping) {
        var whole = grouped(typed, grouping);
        if (whole != null) {
            return whole.isEmpty() ? null : whole;
        }
        var other = typed.indexOf(grouping);
        if (other < 0 || typed.indexOf(grouping, other + 1) >= 0) {
            return null;
        }
        var before = typed.substring(0, other);
        var after = typed.substring(other + 1);
        if ((before.isEmpty() || DIGITS.matcher(before)
                .matches()) && DIGITS.matcher(after)
                        .matches()) {
            return (before.isEmpty() ? "0" : before) + "." + after;
        }
        return null;
    }

    /** Digits, maybe grouped by threes, without their separators; empty for none; {@code null} when not so. */
    private static String grouped(String text, char grouping) {
        if (text.isEmpty() || DIGITS.matcher(text)
                .matches()) {
            return text;
        }
        var groups = text.split(Pattern.quote(String.valueOf(grouping)), -1);
        if (groups[0].isEmpty() || groups[0].length() > 3 || !DIGITS.matcher(groups[0])
                .matches()) {
            return null;
        }
        for (var i = 1; i < groups.length; i++) {
            if (groups[i].length() != 3 || !DIGITS.matcher(groups[i])
                    .matches()) {
                return null;
            }
        }
        return String.join("", groups);
    }
}

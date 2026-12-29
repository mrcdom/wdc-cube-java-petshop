package br.com.wdc.petshop.i18n;

import java.text.Collator;
import java.util.Comparator;
import java.util.Locale;

/**
 * The order of texts in a language, as the database orders them (its ICU collations {@code xx-XX-u-kn}, pet shop D31)
 * and the web's {@code Intl.Collator(language, { numeric: true })}: the language's letters, the numbers by their value
 * ({@code Ração 2 kg} before {@code Ração 10 kg}), accents and case only breaking ties. A list a screen or an action
 * sorts in memory takes it, so it reads in the same order as one the database sorted.
 */
public final class Collation {

    private Collation() {
    }

    /** The order of texts in {@code language} (a tag of the catalog's, or any); {@code null} after any text. */
    public static Comparator<String> of(String language) {
        var collator = Collator.getInstance(Locale.forLanguageTag(language == null ? "" : language));
        collator.setStrength(Collator.TERTIARY);
        var primary = (Collator) collator.clone();
        primary.setStrength(Collator.PRIMARY);
        Comparator<String> order = (a, b) -> {
            var byLetters = compare(a, b, primary);
            return byLetters != 0 ? byLetters : compare(a, b, collator);
        };
        return Comparator.nullsLast(order);
    }

    /** The texts run by run: a run of digits against another by value, else by the collator. */
    private static int compare(String a, String b, Collator collator) {
        var i = 0;
        var j = 0;
        while (i < a.length() && j < b.length()) {
            var endA = runEnd(a, i);
            var endB = runEnd(b, j);
            var runA = a.substring(i, endA);
            var runB = b.substring(j, endB);
            var digitsA = Character.isDigit(a.charAt(i));
            var digitsB = Character.isDigit(b.charAt(j));
            int order;
            if (digitsA && digitsB) {
                order = byValue(runA, runB);
            } else {
                order = collator.compare(runA, runB);
            }
            if (order != 0) {
                return order;
            }
            i = endA;
            j = endB;
        }
        return Integer.compare(a.length() - i, b.length() - j);
    }

    /** Where the run of digits, or of anything else, that starts at {@code from} ends. */
    private static int runEnd(String text, int from) {
        var digits = Character.isDigit(text.charAt(from));
        var end = from + 1;
        while (end < text.length() && Character.isDigit(text.charAt(end)) == digits) {
            end++;
        }
        return end;
    }

    /** Two runs of digits by their value, however long, the one with fewer leading zeros first on a tie. */
    private static int byValue(String a, String b) {
        var strippedA = a.replaceFirst("^0+(?=.)", "");
        var strippedB = b.replaceFirst("^0+(?=.)", "");
        if (strippedA.length() != strippedB.length()) {
            return Integer.compare(strippedA.length(), strippedB.length());
        }
        var order = strippedA.compareTo(strippedB);
        return order != 0 ? order : Integer.compare(a.length(), b.length());
    }
}

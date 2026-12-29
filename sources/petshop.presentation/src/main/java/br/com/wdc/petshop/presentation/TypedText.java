package br.com.wdc.petshop.presentation;

/**
 * A text a field keeps of what was typed, and a search: cut by characters as a person counts them (a code point, so an
 * emoji is never split in half), a search trimmed, none when blank.
 */
public final class TypedText {

    /** The longest search a list takes. */
    public static final int MAX_SEARCH = 80;

    private TypedText() {
    }

    /** {@code text} with at most {@code max} characters; empty for {@code null}. */
    public static String cut(String text, int max) {
        if (text == null) {
            return "";
        }
        if (text.codePointCount(0, text.length()) <= max) {
            return text;
        }
        return text.substring(0, text.offsetByCodePoints(0, max));
    }

    /** {@code text} trimmed and cut to {@code max}; {@code null} when blank. */
    public static String trimmed(String text, int max) {
        return text == null || text.isBlank() ? null : cut(text.strip(), max);
    }

    /** A search as typed or in the address: trimmed, at most {@value #MAX_SEARCH}; {@code null} for none. */
    public static String search(String text) {
        return trimmed(text, MAX_SEARCH);
    }
}

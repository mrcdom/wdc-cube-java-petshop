package br.com.wdc.petshop.presentation;

import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.commons.storage.ClientStorage;
import br.com.wdc.petshop.presentation.presenter.RootScope.Appearance;

/**
 * The reader's appearance: the theme, the density, the font and the language. It is the reader's, not the screen's:
 * kept in their browser ({@link StorageKeys#APPEARANCE}), out of the address; the page applies it (the root scope's
 * {@code appearance}), and reads the language before it connects, so that a change of it reloads the page.
 */
public final class Appearances {

    /** In pixels; 0, the first, the theme's. */
    public static final List<Integer> FONT_SIZES = List.of(0, 12, 13, 14, 15, 16);

    public static final List<String> LANGUAGES = List.of("pt-BR", "en-US", "it-IT");

    /** Who never chose: the light theme, comfortable, the theme's font, the browser's language. */
    public static final Appearance DEFAULT = new Appearance(Theme.LIGHT, Density.COMFORTABLE, 0, FontFamily.THEME, null);

    private Appearances() {
    }

    /** The page's colours; the first, the default. */
    public enum Theme implements Coded {

        /** Light. */
        LIGHT("light"),

        /** Dark. */
        DARK("dark"),

        /** The system's, light or dark. */
        SYSTEM("system");

        private final String code;

        Theme(String code) {
            this.code = code;
        }

        @Override
        public String code() {
            return this.code;
        }
    }

    /** How close the page's elements sit; the first, the default. */
    public enum Density implements Coded {

        /** With room. */
        COMFORTABLE("comfortable"),

        /** Close, more on the screen. */
        COMPACT("compact");

        private final String code;

        Density(String code) {
            this.code = code;
        }

        @Override
        public String code() {
            return this.code;
        }
    }

    /** The interface's font; the first, the default. */
    public enum FontFamily implements Coded {

        /** The theme's. */
        THEME("theme"),

        /** Arial. */
        ARIAL("arial"),

        /** Verdana. */
        VERDANA("verdana"),

        /** Georgia. */
        GEORGIA("georgia"),

        /** Trebuchet MS. */
        TREBUCHET("trebuchet");

        private final String code;

        FontFamily(String code) {
            this.code = code;
        }

        @Override
        public String code() {
            return this.code;
        }
    }

    /** The stored one; what is unknown falls back to the default (the storage is input from outside too). */
    public static Appearance read(ClientStorage store) {
        var text = store == null ? null : store.get(StorageKeys.APPEARANCE);
        var theme = DEFAULT.theme;
        var density = DEFAULT.density;
        var fontSize = DEFAULT.fontSize;
        var fontFamily = DEFAULT.fontFamily;
        String language = null;
        for (var part : (text == null ? "" : text).split(";")) {
            var pair = part.split("=", 2);
            if (pair.length < 2) {
                continue;
            }
            var value = pair[1].strip();
            switch (pair[0].strip()) {
            case "theme" -> theme = Coded.of(Theme.class, value, theme);
            case "density" -> density = Coded.of(Density.class, value, density);
            case "size" -> fontSize = value.matches("\\d{1,2}") && FONT_SIZES.contains(Integer.valueOf(value))
                    ? Integer.valueOf(value) : fontSize;
            case "family" -> fontFamily = Coded.of(FontFamily.class, value, fontFamily);
            case "language" -> language = LANGUAGES.contains(value) ? value : null;
            default -> {
            }
            }
        }
        return new Appearance(theme, density, fontSize, fontFamily, language);
    }

    /** Keeps it; the default takes the key away. */
    public static void write(ClientStorage store, Appearance appearance) {
        if (appearance == null || DEFAULT.equals(appearance)) {
            store.remove(StorageKeys.APPEARANCE);
            return;
        }
        var parts = new ArrayList<String>();
        parts.add("theme=" + appearance.theme.code());
        parts.add("density=" + appearance.density.code());
        parts.add("size=" + appearance.fontSize);
        parts.add("family=" + appearance.fontFamily.code());
        if (appearance.language != null) {
            parts.add("language=" + appearance.language);
        }
        store.set(StorageKeys.APPEARANCE, String.join(";", parts));
    }
}

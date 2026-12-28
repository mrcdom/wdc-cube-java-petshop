package br.com.wdc.petshop.api.impl.pet;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * A pet's drawn portrait (pet shop D36), ported from the TypeScript pet shop's {@code images/svg.ts}: a 240 × 240
 * SVG by species, coat color and breed group; the same pet and variant, the same drawing.
 */
final class AuxPetPortraits {

    /** The coats' colors, by the coat's name in English (its default text). */
    static final Map<String, String> COAT_COLORS = Map.ofEntries(Map.entry("Fawn", "#c98b4a"), Map.entry("Black",
            "#2b2b2b"), Map.entry("White", "#f4f1ea"), Map.entry("Tricolor", "#8a5a33"),
            Map.entry("Brindle",
                    "#7a5230"),
            Map.entry("Brown", "#6b4226"), Map.entry("Golden", "#d9a441"), Map.entry("Grey",
                    "#8e9196"),
            Map.entry("Beige", "#d8c3a0"), Map.entry("Black and white", "#3a3a3a"), Map
                    .entry("Tabby", "#9a7a55"),
            Map.entry("Orange", "#e8892f"), Map.entry("Tuxedo",
                    "#262626"),
            Map.entry("Tortoiseshell", "#5a3b2a"), Map.entry(
                    "Colorpoint", "#e9dcc4"),
            Map.entry("Cream", "#efe0bf"), Map
                    .entry("Yellow", "#f2cf3a"),
            Map.entry("Green",
                    "#5aa64b"),
            Map.entry("Blue", "#4f86c6"), Map
                    .entry("Harlequin", "#c2563a"),
            Map
                    .entry("Spotted", "#b08a64"),
            Map
                    .entry("Red", "#cf3b33"),
            Map.entry("Silver", "#c8ccd2"));

    /** The color of a coat not in the list. */
    static final String DEFAULT_COLOR = "#b08a64";

    /** The breed groups that change the drawing, by their name in English. */
    static final String PARROTS = "Parrots";

    static final String LAGOMORPHS = "Lagomorphs";

    static final String TURTLES = "Turtles and tortoises";

    private AuxPetPortraits() {
    }

    /** The portrait's SVG, in UTF-8. */
    static byte[] svg(long id, String name, String speciesId, String coat, String group, int variant) {
        var color = COAT_COLORS.getOrDefault(coat == null ? "" : coat, DEFAULT_COLOR);
        return draw(id, name, speciesId, color, group == null ? "" : group, variant).getBytes(StandardCharsets.UTF_8);
    }

    static String draw(long id, String name, String speciesId, String fur, String group, int variant) {
        var seed = hash(id + ":" + variant);
        var bg = hsl(seed % 360, 55, 88);
        var dark = shade(fur, 0.6);
        var light = shade(fur, 1.35);
        var tilt = (int) ((seed >>> 9) % 21) - 10;
        String body;
        switch (speciesId == null ? "" : speciesId) {
        case "dog" -> {
            var floppy = seed % 3 != 0;
            var ears = floppy
                    ? "<ellipse cx=\"72\" cy=\"112\" rx=\"24\" ry=\"44\" fill=\"" + dark
                            + "\" transform=\"rotate(18 72 112)\"/>"
                            + "<ellipse cx=\"168\" cy=\"112\" rx=\"24\" ry=\"44\" fill=\""
                            + dark + "\" transform=\"rotate(-18 168 112)\"/>"
                    : "<path d=\"M70 92 L84 34 L112 80Z\" fill=\"" + dark + "\"/>"
                            + "<path d=\"M170 92 L156 34 L128 80Z\" fill=\""
                            + dark + "\"/>";
            body = ears + "<circle cx=\"120\" cy=\"118\" r=\"62\" fill=\"" + fur
                    + "\"/><ellipse cx=\"120\" cy=\"146\" rx=\"34\" ry=\"26\" fill=\"" + light + "\"/>" + eyes(120, 108,
                            22, 7)
                    + "<ellipse cx=\"120\" cy=\"136\" rx=\"12\" ry=\"9\" fill=\"#2a1d17\"/>"
                    + "<path d=\"M120 145 q-10 12 -20 4 M120 145 q10 12 20 4\" stroke=\"#2a1d17\" "
                    + "stroke-width=\"3\" fill=\"none\"/>"
                    + (seed % 4 == 0 ? "<path d=\"M112 156 q8 20 16 0\" fill=\"#e86a7a\"/>" : "");
        }
        case "cat" -> body = "<path d=\"M66 96 L74 30 L114 70Z\" fill=\"" + fur
                + "\"/><path d=\"M174 96 L166 30 L126 70Z\" fill=\"" + fur + "\"/>"
                + "<path d=\"M76 84 L80 46 L104 70Z\" fill=\"#f2a7b5\"/>"
                + "<path d=\"M164 84 L160 46 L136 70Z\" fill=\"#f2a7b5\"/>"
                + "<circle cx=\"120\" cy=\"122\" r=\"60\" fill=\"" + fur
                + "\"/><ellipse cx=\"120\" cy=\"146\" rx=\"26\" ry=\"18\" fill=\"" + light + "\"/>"
                + "<ellipse cx=\"98\" cy=\"112\" rx=\"9\" ry=\"12\" fill=\"#3c8f3c\"/>"
                + "<ellipse cx=\"142\" cy=\"112\" rx=\"9\" ry=\"12\" fill=\"#3c8f3c\"/>"
                + "<ellipse cx=\"98\" cy=\"112\" rx=\"3\" ry=\"10\" fill=\"#111\"/>"
                + "<ellipse cx=\"142\" cy=\"112\" rx=\"3\" ry=\"10\" fill=\"#111\"/>"
                + "<path d=\"M114 136 h12 l-6 7z\" fill=\"#e07a8a\"/>"
                + "<path d=\"M84 140 h-34 M84 148 h-30 M156 140 h34 M156 148 h30\" stroke=\""
                + dark + "\" stroke-width=\"2\"/>";
        case "bird" -> body = "<ellipse cx=\"120\" cy=\"140\" rx=\"54\" ry=\"64\" fill=\"" + fur
                + "\"/><ellipse cx=\"150\" cy=\"150\" rx=\"26\" ry=\"40\" fill=\"" + dark
                + "\" transform=\"rotate(-20 150 150)\"/>" + "<circle cx=\"112\" cy=\"92\" r=\"40\" fill=\"" + fur
                + "\"/><path d=\"M76 92 L50 102 L78 108Z\" fill=\"#f0b43c\"/>"
                + "<circle cx=\"104\" cy=\"86\" r=\"7\" fill=\"#222\"/>"
                + "<circle cx=\"106\" cy=\"84\" r=\"2\" fill=\"#fff\"/>"
                + (PARROTS.equals(group) ? "<path d=\"M112 52 q-6 -26 8 -34 q-2 18 6 30z\" fill=\"" + light
                        + "\"/><circle cx=\"128\" cy=\"100\" r=\"9\" fill=\"#f08a4b\" opacity=\".8\"/>" : "");
        case "rodent" -> {
            var ears = LAGOMORPHS.equals(group)
                    ? "<ellipse cx=\"96\" cy=\"58\" rx=\"14\" ry=\"44\" fill=\"" + fur
                            + "\"/><ellipse cx=\"144\" cy=\"58\" rx=\"14\" ry=\"44\" fill=\"" + fur
                            + "\"/><ellipse cx=\"96\" cy=\"60\" rx=\"6\" ry=\"32\" fill=\"#f2a7b5\"/>"
                            + "<ellipse cx=\"144\" cy=\"60\" rx=\"6\" ry=\"32\" fill=\"#f2a7b5\"/>"
                    : "<circle cx=\"80\" cy=\"84\" r=\"20\" fill=\"" + dark + "\"/>"
                            + "<circle cx=\"160\" cy=\"84\" r=\"20\" fill=\""
                            + dark
                            + "\"/><circle cx=\"80\" cy=\"84\" r=\"10\" fill=\"#f2a7b5\"/>"
                            + "<circle cx=\"160\" cy=\"84\" r=\"10\" fill=\"#f2a7b5\"/>";
            body = ears + "<ellipse cx=\"120\" cy=\"138\" rx=\"66\" ry=\"58\" fill=\"" + fur
                    + "\"/><ellipse cx=\"120\" cy=\"156\" rx=\"30\" ry=\"22\" fill=\"" + light + "\"/>" + eyes(120, 124,
                            26, 6)
                    + "<circle cx=\"120\" cy=\"146\" r=\"6\" fill=\"#e07a8a\"/>"
                    + "<rect x=\"114\" y=\"154\" width=\"5\" height=\"9\" fill=\"#fff\"/>"
                    + "<rect x=\"121\" y=\"154\" width=\"5\" height=\"9\" fill=\"#fff\"/>";
        }
        case "reptile" -> body = TURTLES.equals(group)
                ? "<ellipse cx=\"120\" cy=\"140\" rx=\"70\" ry=\"46\" fill=\"" + dark
                        + "\"/><path d=\"M80 130 l20 -24 h40 l20 24 l-20 24 h-40z\" fill=\"" + fur + "\" stroke=\""
                        + shade(fur, 0.5) + "\" stroke-width=\"3\"/>"
                        + "" + "<ellipse cx=\"200\" cy=\"130\" rx=\"22\" ry=\"16\" fill=\""
                        + light + "\"/><circle cx=\"206\" cy=\"126\" r=\"4\" fill=\"#222\"/>"
                        + "<ellipse cx=\"80\" cy=\"182\" rx=\"14\" ry=\"9\" fill=\""
                        + light + "\"/><ellipse cx=\"160\" cy=\"182\" rx=\"14\" ry=\"9\" fill=\"" + light + "\"/>"
                : "<path d=\"M30 150 q60 -60 140 -20 q30 10 46 0 q-10 30 -46 30 q-60 10 -140 -10z\" fill=\"" + fur
                        + "\"/><circle cx=\"188\" cy=\"132\" r=\"5\" fill=\"#222\"/>"
                        + "<path d=\"M70 140 l-10 30 M110 136 l-6 34 M140 140 l8 30\" stroke=\"" + dark
                        + "\" stroke-width=\"8\" stroke-linecap=\"round\"/><circle cx=\"90\" cy=\"134\" r=\"5\" fill=\""
                        + dark + "\"/><circle cx=\"124\" cy=\"128\" r=\"5\" fill=\"" + dark + "\"/>";
        case "fish" -> body = "<path d=\"M170 120 L214 84 L214 156Z\" fill=\"" + dark
                + "\"/><ellipse cx=\"116\" cy=\"120\" rx=\"66\" ry=\"44\" fill=\"" + fur + "\"/>"
                + "<path d=\"M100 78 q20 -26 40 2\" fill=\"" + dark
                + "\"/><circle cx=\"80\" cy=\"110\" r=\"8\" fill=\"#222\"/>"
                + "<circle cx=\"82\" cy=\"108\" r=\"3\" fill=\"#fff\"/>"
                + "<path d=\"M120 90 q-14 30 0 60\" stroke=\"" + light
                + "\" stroke-width=\"4\" fill=\"none\"/>"
                + "<circle cx=\"40\" cy=\"70\" r=\"6\" fill=\"#fff\" opacity=\".7\"/>"
                + "<circle cx=\"30\" cy=\"50\" r=\"4\" fill=\"#fff\" opacity=\".7\"/>";
        // a species with no drawing of its own (the species are data, pet shop D62): a paw
        default -> body = "<ellipse cx=\"120\" cy=\"150\" rx=\"46\" ry=\"38\" fill=\"" + fur + "\"/>"
                + "<ellipse cx=\"70\" cy=\"100\" rx=\"16\" ry=\"21\" fill=\"" + fur + "\"/>"
                + "<ellipse cx=\"102\" cy=\"76\" rx=\"16\" ry=\"22\" fill=\"" + fur + "\"/>"
                + "<ellipse cx=\"138\" cy=\"76\" rx=\"16\" ry=\"22\" fill=\"" + fur + "\"/>"
                + "<ellipse cx=\"170\" cy=\"100\" rx=\"16\" ry=\"21\" fill=\"" + fur + "\"/>";
        }
        var title = escape(name == null ? "" : name);
        return "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 240 240\" width=\"240\" height=\"240\" "
                + "role=\"img\" aria-label=\""
                + title + "\"><title>" + title + "</title><rect width=\"240\" height=\"240\" rx=\"24\" fill=\"" + bg
                + "\"/><g transform=\"rotate(" + tilt + " 120 120)\">" + body + "</g></svg>";
    }

    /** The two eyes, with their glints. */
    private static String eyes(int cx, int cy, int gap, double r) {
        return "<circle cx=\"" + (cx - gap) + "\" cy=\"" + cy + "\" r=\"" + number(r) + "\" fill=\"#222\"/>"
                + "<circle cx=\""
                + (cx + gap) + "\" cy=\"" + cy + "\" r=\"" + number(r) + "\" fill=\"#222\"/>" + "<circle cx=\""
                + (cx - gap + 2) + "\" cy=\"" + (cy - 2) + "\" r=\"" + number(r / 3) + "\" fill=\"#fff\"/><circle cx=\""
                + (cx + gap + 2) + "\" cy=\"" + (cy - 2) + "\" r=\"" + number(r / 3) + "\" fill=\"#fff\"/>";
    }

    /** A number as JavaScript writes it: no ".0" for a whole one. */
    private static String number(double value) {
        return value == Math.rint(value) ? Long.toString((long) value) : Double.toString(value);
    }

    /** FNV-1a over the text's UTF-16 units, unsigned, as {@code hashText} does. */
    static long hash(String text) {
        var hash = 0x811c9dc5;
        for (var i = 0; i < text.length(); i++) {
            hash ^= text.charAt(i);
            hash *= 0x01000193;
        }
        return Integer.toUnsignedLong(hash);
    }

    private static String hsl(long h, int s, int l) {
        return "hsl(" + h + " " + s + "% " + l + "%)";
    }

    /** Darkens ({@code factor < 1}) or lightens ({@code > 1}) a {@code #rrggbb} color. */
    static String shade(String hex, double factor) {
        var n = Integer.parseInt(hex.substring(1), 16);
        var r = channel((n >> 16) & 255, factor);
        var g = channel((n >> 8) & 255, factor);
        var b = channel(n & 255, factor);
        return String.format("#%06x", (r << 16) | (g << 8) | b);
    }

    private static int channel(int v, double factor) {
        var shaded = factor > 1 ? v + (255 - v) * (factor - 1) : v * factor;
        return (int) Math.max(0, Math.min(255, Math.round(shaded)));
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}

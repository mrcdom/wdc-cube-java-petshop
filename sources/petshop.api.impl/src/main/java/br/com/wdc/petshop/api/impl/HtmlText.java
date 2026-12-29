package br.com.wdc.petshop.api.impl;

import java.io.IOException;
import java.io.UncheckedIOException;

import org.owasp.html.Encoding;

/** A text put into an HTML the server writes (a receipt, a portrait's SVG), escaped for a text or an attribute. */
public final class HtmlText {

    private HtmlText() {
    }

    /** {@code text} with what HTML and XML read as markup escaped, quotes included; {@code null} is empty. */
    public static String escaped(String text) {
        if (text == null) {
            return "";
        }
        var out = new StringBuilder(text.length() + 16);
        try {
            Encoding.encodeRcdataOnto(text, out);
        } catch (IOException e) {
            throw new UncheckedIOException(e); // a StringBuilder does not throw
        }
        return out.toString();
    }
}

package br.com.wdc.petshop.api.impl.pet;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.safety.Safelist;

/**
 * A medical note's HTML, sanitized by an allow list as the TypeScript pet shop does: the text formats, the lists, the
 * headings, the tables, links and images; no script, no event handler, a link or an image only to a safe address.
 * Shared on purpose: the campaigns' e-mail is sanitized by it too.
 */
public final class AuxNoteHtml {

    private static final Safelist ALLOWED = new Safelist()
            .addTags("p", "br", "b", "strong", "i", "em", "u", "s", "strike", "sub", "sup", "span", "div", "h1", "h2",
                    "h3", "h4", "ul", "ol", "li", "blockquote", "pre", "code", "a", "img", "table", "thead", "tbody",
                    "tr", "th", "td", "hr", "font", "mark")
            .addAttributes(":all", "title", "style", "align")
            .addAttributes("a", "href", "target")
            .addAttributes("img", "src", "alt", "width", "height")
            .addAttributes("td", "colspan", "rowspan", "width")
            .addAttributes("th", "colspan", "rowspan", "width")
            .addAttributes("font", "color")
            .addProtocols("a", "href", "http", "https", "mailto", "#")
            .addProtocols("img", "src", "http", "https", "data");

    private AuxNoteHtml() {
    }

    /** {@code html} with only what the allow list keeps; a style with {@code url(}, an expression or a script, out. */
    public static String sanitized(String html) {
        var clean = Jsoup.clean(html == null ? "" : html, "", ALLOWED, new Document.OutputSettings().prettyPrint(
                false));
        var document = Jsoup.parseBodyFragment(clean);
        document.select("[style]")
                .forEach(element -> {
                    if (element.attr("style")
                            .matches("(?is).*(expression|url\\s*\\(|javascript:|@import).*")) {
                        element.removeAttr("style");
                    }
                });
        document.select("img[src]")
                .forEach(element -> {
                    var src = element.attr("src")
                            .toLowerCase(java.util.Locale.ROOT);
                    if (src.startsWith("data:") && !src.matches("data:image/(png|jpeg|gif|webp);.*")) {
                        element.removeAttr("src");
                    }
                });
        document.outputSettings()
                .prettyPrint(false);
        return document.body()
                .html();
    }
}

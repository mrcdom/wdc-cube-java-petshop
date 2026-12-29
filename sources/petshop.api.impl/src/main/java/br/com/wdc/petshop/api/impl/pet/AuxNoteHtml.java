package br.com.wdc.petshop.api.impl.pet;

import java.util.Locale;
import java.util.regex.Pattern;

import org.owasp.html.HtmlPolicyBuilder;
import org.owasp.html.PolicyFactory;

/**
 * A medical note's HTML, sanitized by the OWASP sanitizer's allow list, as the TypeScript pet shop does: the text
 * formats, the lists, the headings, the tables, links and images; no script, no event handler, a link or an image only
 * to a safe address, and a style only of the properties the sanitizer's CSS schema allows (no {@code url(}, no
 * expression). A link that opens elsewhere gets {@code rel="noopener noreferrer"}. Shared on purpose: the campaigns'
 * e-mail is sanitized by it too.
 */
public final class AuxNoteHtml {

    /** An image inlined in the note: only these kinds, never an SVG (which may carry a script). */
    private static final Pattern INLINE_IMAGE = Pattern.compile("data:image/(png|jpeg|gif|webp);.*", Pattern.DOTALL);

    private static final PolicyFactory POLICY = new HtmlPolicyBuilder()
            .allowElements("p", "br", "b", "strong", "i", "em", "u", "s", "strike", "sub", "sup", "span", "div", "h1",
                    "h2", "h3", "h4", "ul", "ol", "li", "blockquote", "pre", "code", "a", "img", "table", "thead",
                    "tbody", "tr", "th", "td", "hr", "font", "mark")
            .allowAttributes("title", "align")
            .globally()
            .allowStyling()
            .allowUrlProtocols("http", "https", "mailto", "data")
            .allowAttributes("href")
            .matching((_, _, value) -> isInline(value) ? null : value)
            .onElements("a")
            .allowAttributes("target")
            .onElements("a")
            .requireRelsOnLinks("noopener", "noreferrer")
            .allowAttributes("src")
            .matching((_, _, value) -> !isInline(value) || INLINE_IMAGE.matcher(value.strip()
                    .toLowerCase(Locale.ROOT))
                    .matches() ? value : null)
            .onElements("img")
            .allowAttributes("alt", "width", "height")
            .onElements("img")
            .allowAttributes("colspan", "rowspan", "width")
            .onElements("td", "th")
            .allowAttributes("color")
            .onElements("font")
            .toFactory();

    private AuxNoteHtml() {
    }

    /** {@code html} with only what the allow list keeps. */
    public static String sanitized(String html) {
        return POLICY.sanitize(html == null ? "" : html);
    }

    private static boolean isInline(String url) {
        return url.strip()
                .regionMatches(true, 0, "data:", 0, 5);
    }
}

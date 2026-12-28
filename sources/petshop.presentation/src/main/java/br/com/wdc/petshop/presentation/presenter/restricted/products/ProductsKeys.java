package br.com.wdc.petshop.presentation.presenter.restricted.products;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.api.catalog.CatalogStructs;
import br.com.wdc.petshop.api.catalog.ProductQuery;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;

/**
 * The section {@code products}: the owner of the list's state (the search, the exact name or SKU of a suggestion
 * chosen, the category, the tags, the price range, the stock filter, the page, its size and the order), which the
 * list and the record, its children, read and hand back to it ({@link ProductsPresenter}).
 */
public class ProductsKeys extends RestrictedKeys {

    public static final String PREFIX = "pr";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("products", ProductsPresenter::new);

    /** The page sizes the list offers; the first is the default. */
    public static final List<Integer> PAGE_SIZES = List.of(25, 50, 100);

    /** The most terms an order takes. */
    public static final int MAX_SORT_TERMS = 2;

    /** The longest search. */
    public static final int MAX_SEARCH = 80;

    /** The longest exact name or SKU (a product's name holds 120). */
    public static final int MAX_EXACT = 120;

    /** The most tags the filter takes. */
    public static final int MAX_TAGS = 12;

    /** The price filter's bounds, in cents: R$ 0 to R$ 600; the whole range is no filter. */
    public static final int PRICE_MIN = 0;

    public static final int PRICE_MAX = 60_000;

    private static final class P {
        static final String SEARCH = PREFIX + "-q";
        static final String NAME = PREFIX + "-name";
        static final String SKU = PREFIX + "-sku";
        static final String CATEGORY = PREFIX + "-category";
        static final String TAGS = PREFIX + "-tags";
        static final String PRICE = PREFIX + "-price";
        static final String STOCK = PREFIX + "-stock";
        static final String PAGE = PREFIX + "-page";
        static final String SIZE = PREFIX + "-size";
        static final String SORT = PREFIX + "-sort";
    }

    private static final class A {
        /** The section, which the list and the record find here. */
        static final String CONCEPT = PREFIX + "-concept";
    }

    public ProductsKeys(PetshopApplication app) {
        this(app, null);
    }

    public ProductsKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    protected ProductsKeys(PetshopApplication app, CubeIntent intent, CubePlace place) {
        super(app, intent, place);
    }

    /** The section's state, as the address carries it. */
    public ProductsWhere where() {
        var price = priceOf(intent().getParameterAsString(P.PRICE, null));
        return new ProductsWhere(textOf(intent().getParameterAsString(P.SEARCH, null), MAX_SEARCH), textOf(intent()
                .getParameterAsString(P.NAME, null), MAX_EXACT),
                textOf(intent().getParameterAsString(P.SKU, null), MAX_EXACT), category(), tagsOf(intent()
                        .getParameterAsString(P.TAGS, null)),
                price == null ? null : price[0], price == null ? null : price[1], stockOf(intent().getParameterAsString(
                        P.STOCK, null)),
                page(), size(), sortOf(intent().getParameterAsString(P.SORT, null)));
    }

    public ProductsKeys withWhere(ProductsWhere where) {
        intent().setParameter(P.SEARCH, where.search());
        intent().setParameter(P.NAME, where.name());
        intent().setParameter(P.SKU, where.sku());
        intent().setParameter(P.CATEGORY, where.category());
        intent().setParameter(P.TAGS, where.tags()
                .isEmpty() ? null : String.join(",", where.tags()));
        intent().setParameter(P.PRICE, priceText(where.priceMin(), where.priceMax()));
        intent().setParameter(P.STOCK, where.stock());
        intent().setParameter(P.PAGE, where.page() > 1 ? Integer.valueOf(where.page()) : null);
        intent().setParameter(P.SIZE, where.size() == PAGE_SIZES.get(0) ? null : Integer.valueOf(where.size()));
        intent().setParameter(P.SORT, where.sort()
                .isEmpty() ? null : String.join(",", where.sort()));
        return this;
    }

    private Long category() {
        var id = intent().getParameterAsLong(P.CATEGORY, null);
        return id != null && id > 0 ? id : null;
    }

    private int page() {
        var page = intent().getParameterAsInteger(P.PAGE, null);
        return page != null && page > 1 && page <= 100_000 ? page : 1;
    }

    private int size() {
        var size = intent().getParameterAsInteger(P.SIZE, null);
        return size != null && PAGE_SIZES.contains(size) ? size : PAGE_SIZES.get(0);
    }

    /** The section, while it is on the path. */
    public ProductsPresenter concept() {
        return (ProductsPresenter) intent().getAttribute(A.CONCEPT);
    }

    public ProductsKeys withConcept(ProductsPresenter concept) {
        intent().setAttribute(A.CONCEPT, concept);
        return this;
    }

    /** A text trimmed and cut; {@code null} when blank. */
    public static String textOf(String text, int longest) {
        if (text == null || text.isBlank()) {
            return null;
        }
        var trimmed = text.strip();
        return trimmed.length() > longest ? trimmed.substring(0, longest) : trimmed;
    }

    /** The tags' codes, comma-separated, each once, at most {@link #MAX_TAGS}. */
    public static List<String> tagsOf(String text) {
        var tags = new LinkedHashSet<String>();
        if (text != null) {
            for (var tag : text.split(",")) {
                var code = tag.strip();
                if (code.matches("[a-z0-9][a-z0-9_-]{0,31}") && tags.size() < MAX_TAGS) {
                    tags.add(code);
                }
            }
        }
        return List.copyOf(tags);
    }

    /** One of the stock filters ({@link CatalogStructs#STOCK_FILTERS}); {@code null} otherwise. */
    public static String stockOf(String text) {
        return text != null && CatalogStructs.STOCK_FILTERS.contains(text) ? text : null;
    }

    /** The price range {@code a..b} in reais, within the bounds, in cents; the whole range, or none, is {@code null}. */
    public static int[] priceOf(String text) {
        if (text == null) {
            return null;
        }
        var parts = text.split("\\.\\.", -1);
        if (parts.length != 2) {
            return null;
        }
        try {
            return clamp(centsOf(parts[0]), centsOf(parts[1]));
        } catch (NumberFormatException | ArithmeticException wrong) {
            return null;
        }
    }

    /** The range within the bounds; {@code null} for the whole range, an empty one or one out of them. */
    public static int[] clamp(Integer min, Integer max) {
        if (min == null && max == null) {
            return null;
        }
        var low = Math.max(PRICE_MIN, min == null ? PRICE_MIN : min);
        var high = Math.min(PRICE_MAX, max == null ? PRICE_MAX : max);
        if (low > high || low <= PRICE_MIN && high >= PRICE_MAX) {
            return null;
        }
        return new int[] { low, high };
    }

    private static int centsOf(String reais) {
        return new BigDecimal(reais.strip()
                .replace(',', '.')).movePointRight(2)
                .setScale(0, RoundingMode.HALF_UP)
                .intValueExact();
    }

    /** The range as the address writes it, in reais: {@code 10..49.99}. */
    public static String priceText(Integer min, Integer max) {
        if (min == null || max == null) {
            return null;
        }
        return reais(min) + ".." + reais(max);
    }

    private static String reais(int cents) {
        return BigDecimal.valueOf(cents, 2)
                .stripTrailingZeros()
                .toPlainString();
    }

    /** The terms of an order's text, the unknown ones dropped, at most {@link #MAX_SORT_TERMS}. */
    public static List<String> sortOf(String text) {
        var terms = new ArrayList<String>();
        if (text != null) {
            for (var term : text.split(",")) {
                var parts = term.trim()
                        .split(":", -1);
                if (parts.length == 2 && ProductQuery.SORT_FIELDS.contains(parts[0]) && (parts[1].equals("asc")
                        || parts[1].equals("desc")) && terms.size() < MAX_SORT_TERMS) {
                    terms.add(parts[0] + ":" + parts[1]);
                }
            }
        }
        return List.copyOf(terms);
    }
}

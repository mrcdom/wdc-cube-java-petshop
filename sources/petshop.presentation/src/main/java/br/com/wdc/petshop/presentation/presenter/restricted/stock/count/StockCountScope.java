package br.com.wdc.petshop.presentation.presenter.restricted.stock.count;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.EventOf2;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/**
 * An inventory count of a category at the unit ({@link StockCountPresenter}): the category (in the address), its
 * products (its descendants' too) with their stock, what was counted (a draft, gone with the dialog), the discrepancies
 * and their balance before the adjustments are applied.
 */
public class StockCountScope extends Scope {

    public static final String CLASS_ID = "8a853a9f1be4";

    public final Prop<String> unitName = prop("unitName", "");

    /** The categories with products, in the tree's order. */
    public final Prop<List<CategoryChoice>> categories = prop("categories", List.of());

    /** The category counted; {@code null}: none chosen. */
    public final Prop<Long> category = prop("category");

    /** The page's products, by name. */
    public final Prop<List<CountRow>> rows = prop("rows", List.of());

    /** The page, from 1. */
    public final Prop<Integer> page = prop("page", 1);

    /** Rows per page. */
    public final Prop<Integer> pageSize = prop("pageSize", StockCountPresenter.PAGE_SIZE);

    /** The category's products, on every page. */
    public final Prop<Integer> total = prop("total", 0);

    /** The products counted, on every page. */
    public final Prop<Integer> countedCount = prop("countedCount", 0);

    /** The products counted whose stock differs. */
    public final Prop<Integer> divergentCount = prop("divergentCount", 0);

    /** The discrepancies' sum, in units. */
    public final Prop<Integer> balance = prop("balance", 0);

    public final Prop<Boolean> loading = prop("loading", false);

    public final Prop<Boolean> canApply = prop("canApply", false);

    /** How the adjustments went, or why the stock could not come (kept: a failed navigation keeps it). */
    public final Prop<Message> notice = keptProp("notice", null);

    /** Counts another category; none, or 0, for none. */
    public final EventOf<Long> onCategory = eventOf(1, FormParam.asLong("p.categoryId"));

    /** A product counted: its key and the quantity typed (empty clears it). */
    public final EventOf2<Long, String> onCount = eventOf2(2, FormParam.asLong("p.productId"), FormParam.asString(
            "p.quantity"));

    /** The products not counted yet, counted as their stock. */
    public final Event onFillExpected = event(3);

    /** Forgets what was counted. */
    public final Event onClear = event(4);

    /** Adjusts each product counted whose stock differs to the count. */
    public final Event onApply = event(5);

    /** Back to the stock, as it is. */
    public final Event onClose = event(6);

    /** Another page of the category's products, from 1; what was counted stays. */
    public final EventOf<Integer> onPage = eventOf(7, FormParam.asInt("p.page"));

    /** A category with products, to count */
    public static final class CategoryChoice {

        public Long id;

        /** Its names from the root, joined by › */
        public String path;

        /** Its products and its descendants' */
        public Integer count;

        public CategoryChoice() {
        }

        public CategoryChoice(Long id, String path, Integer count) {
            this.id = id;
            this.path = path;
            this.count = count;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof CategoryChoice that && Objects.equals(this.id, that.id)
                    && Objects.equals(this.path, that.path) && Objects.equals(this.count, that.count);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.path, this.count);
        }
    }

    /** A product of the category, its stock and its count */
    public static final class CountRow {

        public Long productId;

        public String sku;

        /** In the user's language */
        public String productName;

        public String categoryName;

        /** Its stock at the unit */
        public Integer expected;

        /** What was counted; {@code null}: not yet */
        public Integer counted;

        /** Counted less expected; {@code null}: not counted */
        public Integer diff;

        public CountRow() {
        }

        public CountRow(Long productId, String sku, String productName, String categoryName, Integer expected,
                Integer counted, Integer diff) {
            this.productId = productId;
            this.sku = sku;
            this.productName = productName;
            this.categoryName = categoryName;
            this.expected = expected;
            this.counted = counted;
            this.diff = diff;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof CountRow that && Objects.equals(this.productId, that.productId)
                    && Objects.equals(this.sku, that.sku) && Objects.equals(this.productName, that.productName)
                    && Objects.equals(this.categoryName, that.categoryName)
                    && Objects.equals(this.expected, that.expected) && Objects.equals(this.counted, that.counted)
                    && Objects.equals(this.diff, that.diff);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.productId, this.sku, this.productName, this.categoryName, this.expected,
                    this.counted, this.diff);
        }
    }
}

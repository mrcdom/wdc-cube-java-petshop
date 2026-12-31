package br.com.wdc.petshop.presentation.presenter.restricted.stock;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.EventOf2;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.catalog.CatalogStructs.StockStatus;
import br.com.wdc.petshop.api.stock.StockStructs.StockGrouping;
import br.com.wdc.petshop.api.stock.StockStructs.StockMovementKind;
import br.com.wdc.petshop.api.stock.StockStructs.StockSort;
import br.com.wdc.petshop.i18n.Message;

/**
 * The unit's stock ({@link StockPresenter}): its figures (every product's), the list on the server, a page of it,
 * grouped by category or supplier with each group's sums, or not, its alerts alone, its search and order (in the
 * address), and the sums of what the list holds. The view words and formats what it draws.
 */
public class StockScope extends Scope {

    public static final String CLASS_ID = "bbf622c9aac9";

    /** The unit's name. */
    public final Prop<String> unitName = prop("unitName", "");

    /** The unit's products. */
    public final Prop<Integer> productCount = prop("productCount", 0);

    /** The value of the unit's stock, in cents. */
    public final Prop<Long> totalValue = prop("totalValue", 0L);

    /** The unit's products out of stock or under their minimum. */
    public final Prop<Integer> alertCount = prop("alertCount", 0);

    /** The unit's products out of stock. */
    public final Prop<Integer> zeroCount = prop("zeroCount", 0);

    /** How the rows are grouped; {@code null}: a flat list. */
    public final Prop<StockGrouping> group = prop("group");

    public final Prop<Boolean> alerts = prop("alerts", false);

    /** The search, as asked. */
    public final Prop<String> search = prop("search", "");

    /** The page, from 1. */
    public final Prop<Integer> page = prop("page", 1);

    /** Rows per page. */
    public final Prop<Integer> pageSize = prop("pageSize", StockPresenter.PAGE_SIZE);

    /** The order in force: {@code field:asc} or {@code field:desc} terms (a grouping orders by its group first). */
    public final Prop<List<SortTerm<StockSort>>> sort = prop("sort", StockKeys.DEFAULT_SORT);

    public final Prop<List<Row>> rows = prop("rows", List.of());

    /** The groups the page shows, in its order. */
    public final Prop<List<Group>> groups = prop("groups", List.of());

    /** How many products the list holds. */
    public final Prop<Integer> total = prop("total", 0);

    /** The list's sums: the quantity, the shortage and the value (cents). */
    public final Prop<Integer> sumQuantity = prop("sumQuantity", 0);

    public final Prop<Integer> sumShortage = prop("sumShortage", 0);

    public final Prop<Long> sumValue = prop("sumValue", 0L);

    public final Prop<Boolean> loading = prop("loading", false);

    /** Why the stock did not come; the view offers to try again. */
    public final ErrorProp<Message> error = errorProp("error");

    /** Groups by {@code category} or {@code supplier}; empty for none. */
    public final EventOf<StockGrouping> onGroup = eventOf(1, FormParam.asEnum("p.group", StockGrouping.class));

    /** 1: the alerts alone; 0: every product. */
    public final EventOf<Integer> onAlerts = eventOf(2, FormParam.asInt("p.alerts"));

    /** Searches the products' SKU, name, category and supplier. */
    public final EventOf<String> onSearch = eventOf(3, FormParam.asString("p.text"));

    /** Sorts by the terms, comma-separated ({@code value:desc}), from the first page. */
    public final EventOf<List<SortTerm<StockSort>>> onSort = eventOf(4, FormParam.asSort("p.sort", StockSort.class));

    /** Goes to a page, from 1. */
    public final EventOf<Integer> onPage = eventOf(5, FormParam.asInt("p.page"));

    /** Moves a product's stock, in a dialog: the product and the kind (IN, OUT or ADJUSTMENT). */
    public final EventOf2<Long, StockMovementKind> onMove = eventOf2(6, FormParam.asLong("p.productId"), FormParam
            .asEnum("p.kind", StockMovementKind.class));

    /** Moves the stock of a product the dialog asks for. */
    public final Event onNewMovement = event(7);

    /** Counts a category's stock, in a dialog. */
    public final Event onCount = event(8);

    /** Reads the stock again. */
    public final Event onRefresh = event(9);

    /** A product's stock, on the page */
    public static final class Row {

        public Long productId;

        public String sku;

        /** In the user's language */
        public String productName;

        public String categoryName;

        public String supplierName;

        public Integer quantity;

        public Integer minimum;

        /** What lacks to the minimum; 0 for none */
        public Integer shortage;

        /** OK, LOW or OUT_OF_STOCK */
        public StockStatus status;

        /** In cents */
        public Integer cost;

        /** The value tied up, in cents */
        public Integer value;

        /** Empty for none */
        public String batch;

        /** YYYY-MM-DD; {@code null} for never */
        public String expires;

        /** The name of the group it is in; {@code null} without grouping */
        public String group;

        public Row() {
        }

        public Row(Long productId, String sku, String productName, String categoryName, String supplierName,
                Integer quantity, Integer minimum, Integer shortage, StockStatus status, Integer cost, Integer value,
                String batch, String expires, String group) {
            this.productId = productId;
            this.sku = sku;
            this.productName = productName;
            this.categoryName = categoryName;
            this.supplierName = supplierName;
            this.quantity = quantity;
            this.minimum = minimum;
            this.shortage = shortage;
            this.status = status;
            this.cost = cost;
            this.value = value;
            this.batch = batch;
            this.expires = expires;
            this.group = group;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Row that && Objects.equals(this.productId, that.productId)
                    && Objects.equals(this.sku, that.sku) && Objects.equals(this.productName, that.productName)
                    && Objects.equals(this.categoryName, that.categoryName)
                    && Objects.equals(this.supplierName, that.supplierName)
                    && Objects.equals(this.quantity, that.quantity) && Objects.equals(this.minimum, that.minimum)
                    && Objects.equals(this.shortage, that.shortage) && Objects.equals(this.status, that.status)
                    && Objects.equals(this.cost, that.cost) && Objects.equals(this.value, that.value)
                    && Objects.equals(this.batch, that.batch) && Objects.equals(this.expires, that.expires)
                    && Objects.equals(this.group, that.group);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.productId, this.sku, this.productName, this.categoryName, this.supplierName,
                    this.quantity, this.minimum, this.shortage, this.status, this.cost, this.value, this.batch,
                    this.expires, this.group);
        }
    }

    /** A group the page shows, with its sums over every one of its rows (not the page's alone) */
    public static final class Group {

        /** The category's or the supplier's name */
        public String name;

        /** Its products */
        public Integer count;

        public Integer quantity;

        public Integer shortage;

        /** In cents */
        public Long value;

        public Group() {
        }

        public Group(String name, Integer count, Integer quantity, Integer shortage, Long value) {
            this.name = name;
            this.count = count;
            this.quantity = quantity;
            this.shortage = shortage;
            this.value = value;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Group that && Objects.equals(this.name, that.name)
                    && Objects.equals(this.count, that.count) && Objects.equals(this.quantity, that.quantity)
                    && Objects.equals(this.shortage, that.shortage) && Objects.equals(this.value, that.value);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.name, this.count, this.quantity, this.shortage, this.value);
        }
    }
}

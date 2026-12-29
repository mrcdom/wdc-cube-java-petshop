package br.com.wdc.petshop.api.stock;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.JsonRecord;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.petshop.api.stock.StockStructs.StockGrouping;
import br.com.wdc.petshop.api.stock.StockStructs.StockRow;
import br.com.wdc.petshop.api.stock.StockStructs.StockSort;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * A page of a unit's stock, a row per product: its alerts alone (out of it, or under the minimum), a category's and its
 * descendants', the words searched, when asked; grouped by category or supplier (the group first in the order), in the
 * order asked (by the product's name when none is); past the last page, the last. With the sums of the rows listed, of
 * each group on the page, and of the unit's whole stock.
 */
public final class StockQuery implements ApiAction<StockQuery.Outcome> {

    /** How many rows a page has when the request does not say. */
    public static final int DEFAULT_SIZE = 50;

    /** The most rows a page has. */
    public static final int MAX_SIZE = 100;

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long unitId;

    private final Boolean alert;

    private final Long categoryId;

    private final String search;

    private final StockGrouping group;

    private final List<SortTerm<StockSort>> sort;

    private final Integer page;

    private final Integer size;

    public StockQuery() {
        this(null, null, null, null, null, null, null, null);
    }

    private StockQuery(Long unitId, Boolean alert, Long categoryId, String search, StockGrouping group,
            List<SortTerm<StockSort>> sort, Integer page, Integer size) {
        this.unitId = unitId;
        this.alert = alert;
        this.categoryId = categoryId;
        this.search = search;
        this.group = group;
        this.sort = sort;
        this.page = page;
        this.size = size;
    }

    /** The unit: one of the user's; their first when absent. */
    public StockQuery withUnitId(Long unitId) {
        return new StockQuery(unitId, alert, categoryId, search, group, sort, page, size);
    }

    public Long unitId() {
        return unitId;
    }

    /** Only the alerts. */
    public StockQuery withAlert(Boolean alert) {
        return new StockQuery(unitId, alert, categoryId, search, group, sort, page, size);
    }

    public Boolean alert() {
        return alert;
    }

    /** Only the category's and its descendants'. */
    public StockQuery withCategoryId(Long categoryId) {
        return new StockQuery(unitId, alert, categoryId, search, group, sort, page, size);
    }

    public Long categoryId() {
        return categoryId;
    }

    /** The words to find, each starting a word of the SKU, the product's, category's or supplier's name. */
    public StockQuery withSearch(String search) {
        return new StockQuery(unitId, alert, categoryId, search, group, sort, page, size);
    }

    public String search() {
        return search;
    }

    /** The grouping; none when absent. */
    public StockQuery withGroup(StockGrouping group) {
        return new StockQuery(unitId, alert, categoryId, search, group, sort, page, size);
    }

    public StockGrouping group() {
        return group;
    }

    /** The order, after the group's; by the product's name when none. */
    public StockQuery withSort(List<SortTerm<StockSort>> sort) {
        return new StockQuery(unitId, alert, categoryId, search, group, sort, page, size);
    }

    public List<SortTerm<StockSort>> sort() {
        return sort;
    }

    /** The page, from 0; past the last, the last; 0 when absent. */
    public StockQuery withPage(Integer page) {
        return new StockQuery(unitId, alert, categoryId, search, group, sort, page, size);
    }

    public Integer page() {
        return page;
    }

    /** How many rows a page has, 1 to 100; 50 when absent. */
    public StockQuery withSize(Integer size) {
        return new StockQuery(unitId, alert, categoryId, search, group, sort, page, size);
    }

    public Integer size() {
        return size;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * The sums of some rows of the stock
     *
     * @param count      how many rows
     * @param quantity   the sum of their quantities
     * @param shortage   the sum of what each misses to its minimum
     * @param value      the value tied up, in cents
     * @param alerts     how many are out of stock or under the minimum
     * @param outOfStock how many are out of stock
     */
    @Schema(description = "The sums of some rows of the stock")
    @JsonRecord
    public record StockSums(
            @Schema(description = "How many rows") Integer count,
            @Schema(description = "The sum of their quantities") Long quantity,
            @Schema(description = "The sum of what each misses to its minimum") Long shortage,
            @Schema(description = "The value tied up, in cents") Long value,
            @Schema(description = "How many are out of stock or under the minimum") Integer alerts,
            @Schema(description = "How many are out of stock") Integer outOfStock) {

        public static final JsonCodec<StockSums> CODEC = StockQueryStockSumsCodec.INSTANCE;
    }

    /**
     * A group of the page, with the sums of all its rows listed
     *
     * @param name the category's or supplier's name; empty for none
     * @param sums the sums of the group's rows listed, on this page or not
     */
    @Schema(description = "A group of the page, with the sums of all its rows listed")
    @JsonRecord
    public record StockGroup(
            @Schema(description = "The category's or supplier's name; empty for none") String name,
            @Schema(description = "The sums of the group's rows listed, on this page or not") StockSums sums) {

        public static final JsonCodec<StockGroup> CODEC = StockQueryStockGroupCodec.INSTANCE;
    }

    /**
     * A page of a unit's stock
     *
     * @param items      the rows of the page
     * @param page       the page, from 0
     * @param totalPages how many pages there are
     * @param listed     the sums of the rows listed (their count, how many there are)
     * @param groups     the groups of the page's rows, in their order; empty when not grouped
     * @param unit       the sums of the unit's whole stock
     */
    @Schema(description = "A page of a unit's stock")
    @JsonRecord
    public record StockPage(
            @Schema(description = "The rows of the page") List<StockRow> items,
            @Schema(description = "The page, from 0") Integer page,
            @Schema(description = "How many pages there are") Integer totalPages,
            @Schema(description = "The sums of the rows listed (their count, how many there are)") StockSums listed,
            @Schema(description = "The groups of the page's rows, in their order; empty when not grouped") List<StockGroup> groups,
            @Schema(description = "The sums of the unit's whole stock") StockSums unit) {

        public static final JsonCodec<StockPage> CODEC = StockQueryStockPageCodec.INSTANCE;
    }

    /**
     * What it answers.
     *
     * @param page   the page of the stock
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(StockPage page, ApiTiming timing) {
    }

    /** {@code GET /stock}. */
    public static final class Contract extends ActionContract<StockQuery, StockPage, Outcome> {

        private final ActionParam<Long> unitId = query("unit", ParamType.LONG,
                "The unit: one of the user's; their first when absent").atLeast(1);
        private final ActionParam<Boolean> alert = query("alert", ParamType.BOOLEAN, "Only the alerts");
        private final ActionParam<Long> categoryId = query("category", ParamType.LONG,
                "Only the category's and its descendants'").atLeast(1);
        private final ActionParam<String> search = query("q", ParamType.STRING,
                "The words to find, each starting a word of the SKU, the product's, category's or supplier's name, accents and case aside");
        private final ActionParam<StockGrouping> group = query("group", StockGrouping.PARAM,
                "The grouping, first in the order; none when absent");
        private final ActionParam<List<SortTerm<StockSort>>> sort = sortList("sort", StockSort.values(), 4,
                "The order, after the group's; by the product's name when none");
        private final ActionParam<Integer> page = query("page", ParamType.INT,
                "The page, from 0; past the last, the last; 0 when absent").atLeast(0);
        private final ActionParam<Integer> size = query("size", ParamType.INT,
                "How many rows a page has, 1 to 100; 50 when absent")
                        .atLeast(1)
                        .atMost(MAX_SIZE);

        private Contract() {
            super(HttpMethod.GET, "/stock", "stock",
                    "A page of a unit's stock, with its sums",
                    ActionAnswer.of(StockPage.CODEC, StockPage.class),
                    StockStructs.Error.UNIT_NOT_YOURS);
        }

        @Override
        protected void write(ActionRequest request, StockQuery action) {
            request.set(this.unitId, action.unitId());
            request.set(this.alert, action.alert());
            request.set(this.categoryId, action.categoryId());
            request.set(this.search, action.search());
            request.set(this.group, action.group());
            request.set(this.sort, action.sort());
            request.set(this.page, action.page());
            request.set(this.size, action.size());
        }

        @Override
        protected StockQuery read(ActionRequest request) {
            return new StockQuery()
                    .withUnitId(request.get(this.unitId))
                    .withAlert(request.get(this.alert))
                    .withCategoryId(request.get(this.categoryId))
                    .withSearch(request.get(this.search))
                    .withGroup(request.get(this.group))
                    .withSort(request.get(this.sort))
                    .withPage(request.get(this.page))
                    .withSize(request.get(this.size));
        }

        @Override
        protected Outcome outcome(ApiReply<StockPage> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}

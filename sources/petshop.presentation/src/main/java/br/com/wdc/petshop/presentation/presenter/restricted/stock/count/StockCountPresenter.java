package br.com.wdc.petshop.presentation.presenter.restricted.stock.count;

import java.util.Arrays;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.commons.util.PageCount;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.api.catalog.CatalogStructs.CategoryRow;
import br.com.wdc.petshop.api.catalog.CategoryQuery;
import br.com.wdc.petshop.api.stock.InventoryCreate;
import br.com.wdc.petshop.api.stock.InventoryCreate.Count;
import br.com.wdc.petshop.api.stock.InventoryCreate.Inventory;
import br.com.wdc.petshop.api.stock.StockQuery.StockPage;
import br.com.wdc.petshop.api.stock.StockQuery;
import br.com.wdc.petshop.api.stock.StockStructs.StockRow;
import br.com.wdc.petshop.i18n.Collation;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.i18n.TypedNumbers;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.count.StockCountScope.CategoryChoice;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.count.StockCountScope.CountRow;

/**
 * An inventory count of a category at the unit being worked in, in a dialog over the stock: the category in the
 * address, its products and its descendants' read with their stock a page at a time (pet shop D75), the counts typed
 * kept here as a draft across the pages (another category, another unit or the dialog closed forgets them), each with
 * the stock it was counted against. Applied, the products counted whose stock differs are adjusted to the count, the
 * stock is told, and the category is read again.
 */
public class StockCountPresenter extends AbstractCubePresenter<PetshopApplication, StockCountScope> {

    /** The largest count of a product. */
    public static final int MAX_COUNT = 1_000_000;

    /** Rows per page. */
    public static final int PAGE_SIZE = 50;

    /** The modal layer, from the level above on each trip: the release takes the dialog away. */
    private ScopeSlot modalSlot;

    private StockPresenter owner;

    private final Prop<Long> unitId = state("unitId");

    /** The category and the unit of the rows at hand (or on their way). */
    private record Mark(Long categoryId, Long unitId) {
    }

    private final Prop<Mark> loadedFor = state("loadedFor");

    /** The page's products, once they come. */
    private final Prop<List<StockRow>> levels = state("levels", List.of());

    /** What was counted, by product. */
    private final Prop<Map<Long, Integer>> counts = state("counts", Map.of());

    /** The stock each product counted was counted against, by product: what the page showed then. */
    private final Prop<Map<Long, Integer>> expected = state("expected", Map.of());

    /**
     * The products not counted count as their stock: none of them diverges, as the stock never goes below zero (an
     * outflow past it is refused).
     */
    private final Prop<Boolean> filled = state("filled", false);

    /** The page at hand (or on its way), from 1. */
    private final Prop<Integer> page = state("page", 1);

    private record Loaded(Mark mark, int page, StockPage rows) {
    }

    private final Delivery<Loaded> load = this.<Loaded>delivery(this::loaded, this::loadFailed);

    private final Delivery<List<CategoryRow>> categories = this.<List<CategoryRow>>delivery(this::categoriesLoaded,
            this::categoriesFailed)
            .complementary();

    public StockCountPresenter(PetshopApplication app) {
        super(app, new StockCountScope());
        var s = this.scope;
        s.onCategory.bind(this::onCategory);
        s.onCount.bind(this::onCount);
        s.onFillExpected.bind(this::onFillExpected);
        s.onClear.bind(this::onClear);
        s.onApply.bind(this::onApply);
        s.onClose.bind(this::onClose);
        s.onPage.bind(this::onPage);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new StockCountKeys(this.app, intent);
        this.owner = keys.owner();
        this.unitId.set(keys.shell()
                .unitId());
        this.scope.unitName.set(StockPresenter.unitNameOf(this.app, this.unitId.get()));
        this.scope.category.set(keys.category());
        var mark = new Mark(keys.category(), this.unitId.get());
        if (!mark.equals(this.loadedFor.get())) {
            open(mark);
        }
        if (initialization) {
            this.categories.start(() -> this.app.actions()
                    .run(new CategoryQuery())
                    .categories());
        }
        this.modalSlot = keys.modalSlot();
        this.modalSlot.setScope(this.scope);
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new StockCountKeys(this.app, intent).withCategory(this.scope.category.get());
    }

    /** Only while the layer still shows this dialog: from one dialog to another, the next one holds it already. */
    @Override
    public void release() {
        if (this.modalSlot != null && this.app.getRootScope().modal.get() == this.scope) {
            this.modalSlot.setScope(null);
        }
        super.release();
    }

    // :: Events

    private void onCategory(Long categoryId) {
        var chosen = categoryId == null || categoryId <= 0 ? null : categoryId;
        if (chosen != null && this.scope.categories.get()
                .stream()
                .noneMatch(choice -> choice.id.equals(chosen))) {
            return;
        }
        if (!Objects.equals(chosen, this.scope.category.get())) {
            this.scope.category.set(chosen);
            this.scope.notice.set(null);
            open(new Mark(chosen, this.unitId.get()));
        }
    }

    private void onCount(Long productId, String typed) {
        if (productId == null || this.levels.get()
                .stream()
                .noneMatch(level -> level.productId()
                        .equals(productId))) {
            return;
        }
        var count = TypedNumbers.whole(typed, 0, MAX_COUNT);
        var counted = new HashMap<>(this.counts.get());
        var against = new HashMap<>(this.expected.get());
        if (typed == null || typed.isBlank()) {
            counted.remove(productId);
            against.remove(productId);
        } else if (count != null) {
            counted.put(productId, count);
            against.put(productId, this.levels.get()
                    .stream()
                    .filter(level -> level.productId()
                            .equals(productId))
                    .findFirst()
                    .map(StockRow::quantity)
                    .orElse(0));
        }
        this.counts.set(counted);
        this.expected.set(against);
        showRows();
    }

    private void onFillExpected() {
        this.filled.set(true);
        showRows();
    }

    private void onClear() {
        this.counts.set(Map.of());
        this.expected.set(Map.of());
        this.filled.set(false);
        this.scope.notice.set(null);
        showRows();
    }

    private void onPage(Integer asked) {
        var to = new PageCount(this.scope.total.get(), PAGE_SIZE).clamp(asked == null ? 1 : asked);
        var mark = this.loadedFor.get();
        if (to != this.page.get() && mark != null && mark.categoryId() != null) {
            loadPage(mark, to);
        }
    }

    /** The discrepancies adjusted: the stock is told, and the category read again. */
    private void onApply() {
        if (!Boolean.TRUE.equals(this.scope.canApply.get())) {
            return;
        }
        var against = this.expected.get();
        var divergent = this.counts.get()
                .entrySet()
                .stream()
                .filter(count -> !count.getValue()
                        .equals(against.get(count.getKey())))
                .map(count -> new Count(count.getKey(), count.getValue()))
                .sorted(Comparator.comparing(Count::productId))
                .toList();
        int adjusted;
        try {
            adjusted = this.app.actions()
                    .run(new InventoryCreate().withInventory(new Inventory(this.unitId.get(), divergent)))
                    .result()
                    .adjusted();
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            this.scope.notice.set(ApiErrorMessages.of(refused));
            return;
        }
        if (this.owner != null) {
            this.owner.refresh();
        }
        open(new Mark(this.scope.category.get(), this.unitId.get()));
        this.scope.notice.set(Messages.stockCountingAdjusted(adjusted));
    }

    /** Back to the stock, as it is: what was counted and not applied is gone. */
    private void onClose() {
        new StockKeys(this.app).flipReplacing();
    }

    // :: Loading

    private void open(Mark mark) {
        this.loadedFor.set(mark);
        this.counts.set(Map.of());
        this.expected.set(Map.of());
        this.filled.set(false);
        this.levels.set(List.of());
        this.page.set(1);
        this.scope.page.set(1);
        this.scope.total.set(0);
        showRows();
        if (mark.categoryId() == null) {
            this.scope.loading.set(false);
            return;
        }
        loadPage(mark, 1);
    }

    /** The page {@code page} (from 1) of the category's products, by name. */
    private void loadPage(Mark mark, int page) {
        this.page.set(page);
        this.scope.loading.set(true);
        this.load.start(() -> new Loaded(mark, page, this.app.actions()
                .run(new StockQuery()
                        .withUnitId(mark.unitId())
                        .withCategoryId(mark.categoryId())
                        .withPage(page - 1)
                        .withSize(PAGE_SIZE))
                .page()));
    }

    private void loaded(Loaded loaded) {
        if (!loaded.mark()
                .equals(this.loadedFor.get()) || loaded.page() != this.page.get()) {
            return;
        }
        var rows = loaded.rows();
        this.levels.set(rows.items());
        this.page.set(rows.page() + 1);
        this.scope.page.set(this.page.get());
        this.scope.total.set(rows.listed()
                .count());
        this.scope.loading.set(false);
        showRows();
    }

    private void loadFailed(Exception caught) {
        this.loadedFor.set(null);
        this.scope.loading.set(false);
        this.scope.notice.set(caught instanceof ApiException refused ? ApiErrorMessages.of(refused)
                : Messages.stockCountingLevelsFailed());
    }

    private void categoriesLoaded(List<CategoryRow> rows) {
        var collator = Collation.of(this.app.language());
        var children = new LinkedHashMap<Long, List<CategoryRow>>();
        for (var row : rows) {
            children.computeIfAbsent(row.parentId(), _ -> new ArrayList<>())
                    .add(row);
        }
        var choices = new ArrayList<CategoryChoice>();
        walk(children, null, "", collator, choices, 0);
        this.scope.categories.set(List.copyOf(choices));
    }

    /** The tree from the parent down, each one's children by name; the categories with products are offered. */
    private static void walk(Map<Long, List<CategoryRow>> children, Long parentId, String path,
            Comparator<String> collator,
            List<CategoryChoice> into, int depth) {
        if (depth > 10) {
            return;
        }
        var kids = new ArrayList<>(children.getOrDefault(parentId, List.of()));
        kids.sort((a, b) -> collator.compare(a.name(), b.name()));
        for (var category : kids) {
            var label = path.isEmpty() ? category.name() : path + " › " + category.name();
            if (category.productCount() > 0) {
                into.add(new CategoryChoice(category.id(), label, category.productCount()));
            }
            walk(children, category.id(), label, collator, into, depth + 1);
        }
    }

    private void categoriesFailed(Exception caught) {
        this.scope.notice.set(Messages.stockCountingCategoriesFailed());
    }

    // :: State

    /** The page's rows, and the sums of what was counted on every page. */
    private void showRows() {
        var s = this.scope;
        var byProduct = this.counts.get();
        var against = this.expected.get();
        var isFilled = Boolean.TRUE.equals(this.filled.get());
        s.rows.set(this.levels.get()
                .stream()
                .map(level -> {
                    var counted = byProduct.get(level.productId());
                    var expectedNow = counted == null ? level.quantity() : against.get(level.productId());
                    if (counted == null && isFilled) {
                        counted = level.quantity();
                    }
                    return new CountRow(level.productId(), level.sku(), level.productName(), level.categoryName(),
                            expectedNow, counted, counted == null ? null : counted - expectedNow);
                })
                .toList());
        s.countedCount.set(isFilled ? s.total.get() : byProduct.size());
        var diffs = byProduct.entrySet()
                .stream()
                .mapToInt(count -> count.getValue() - against.getOrDefault(count.getKey(), 0))
                .filter(diff -> diff != 0)
                .toArray();
        s.divergentCount.set(diffs.length);
        s.balance.set(Arrays.stream(diffs)
                .sum());
        s.canApply.set(diffs.length > 0);
    }
}

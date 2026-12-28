package br.com.wdc.petshop.presentation.presenter.restricted.stock.count;

import java.text.Collator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.api.catalog.CatalogStructs.CategoryRow;
import br.com.wdc.petshop.api.catalog.CategoryQuery;
import br.com.wdc.petshop.api.stock.InventoryCreate;
import br.com.wdc.petshop.api.stock.InventoryCreate.Count;
import br.com.wdc.petshop.api.stock.InventoryCreate.Inventory;
import br.com.wdc.petshop.api.stock.StockQuery;
import br.com.wdc.petshop.api.stock.StockStructs.StockRow;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.RootKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.count.StockCountScope.CategoryChoice;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.count.StockCountScope.CountRow;

/**
 * An inventory count of a category at the unit being worked in, in a dialog over the stock: the category in the
 * address, its products and its descendants' read with their stock, the counts typed kept here as a draft (another
 * category, another unit or the dialog closed forgets them). Applied, the products counted whose stock differs are
 * adjusted to the count, the stock is told, and the category is read again.
 */
public class StockCountPresenter extends AbstractCubePresenter<PetshopApplication, StockCountScope> {

    /** The largest count of a product. */
    public static final int MAX_COUNT = 1_000_000;

    /** The modal layer, from the level above on each trip: the release takes the dialog away. */
    private ScopeSlot modalSlot;

    private StockPresenter screen;

    private Long unitId;

    /** The category and the unit of the rows at hand (or on their way). */
    private record Mark(Long categoryId, Long unitId) {
    }

    private Mark loadedFor;

    /** The category's products, once they come. */
    private List<StockRow> levels = List.of();

    /** What was counted, by product. */
    private Map<Long, Integer> counts = new HashMap<>();

    private record Loaded(Mark mark, List<StockRow> rows) {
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
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new StockCountKeys(this.app, intent);
        this.screen = keys.screen();
        this.unitId = new RestrictedKeys(this.app, intent).owner()
                .unitId();
        this.scope.unitName.set(StockPresenter.unitNameOf(this.app, this.unitId));
        this.scope.category.set(keys.category());
        var mark = new Mark(keys.category(), this.unitId);
        if (!mark.equals(this.loadedFor)) {
            open(mark);
        }
        if (initialization) {
            this.categories.start(() -> this.app.actions()
                    .run(new CategoryQuery())
                    .categories());
        }
        this.modalSlot = new RootKeys(this.app, intent).modalSlot();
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
            open(new Mark(chosen, this.unitId));
            this.app.updateHistory();
        }
    }

    private void onCount(Long productId, String typed) {
        if (productId == null || this.levels.stream()
                .noneMatch(level -> level.productId()
                        .equals(productId))) {
            return;
        }
        var text = typed == null ? "" : typed.trim();
        if (text.isEmpty()) {
            this.counts.remove(productId);
        } else if (text.matches("\\d{1,7}") && Integer.parseInt(text) <= MAX_COUNT) {
            this.counts.put(productId, Integer.parseInt(text));
        }
        showRows();
    }

    private void onFillExpected() {
        for (var level : this.levels) {
            this.counts.putIfAbsent(level.productId(), Math.max(0, level.quantity()));
        }
        showRows();
    }

    private void onClear() {
        this.counts = new HashMap<>();
        this.scope.notice.set(null);
        showRows();
    }

    /** The discrepancies adjusted: the stock is told, and the category read again. */
    private void onApply() {
        if (!Boolean.TRUE.equals(this.scope.canApply.get())) {
            return;
        }
        var divergent = this.levels.stream()
                .filter(level -> this.counts.containsKey(level.productId()) && !this.counts.get(level.productId())
                        .equals(level.quantity()))
                .map(level -> new Count(level.productId(), this.counts.get(level.productId())))
                .toList();
        int adjusted;
        try {
            adjusted = this.app.actions()
                    .run(new InventoryCreate().withInventory(new Inventory(this.unitId, divergent)))
                    .result()
                    .adjusted();
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            this.scope.notice.set(ApiErrorMessages.of(refused));
            return;
        }
        if (this.screen != null) {
            this.screen.refresh();
        }
        open(new Mark(this.scope.category.get(), this.unitId));
        this.scope.notice.set(Messages.stockCountingAdjusted(adjusted));
    }

    /** Back to the stock, as it is: what was counted and not applied is gone. */
    private void onClose() {
        new StockKeys(this.app).flipReplacing();
    }

    // :: Loading

    private void open(Mark mark) {
        this.loadedFor = mark;
        this.counts = new HashMap<>();
        this.levels = List.of();
        showRows();
        if (mark.categoryId() == null) {
            this.scope.loading.set(false);
            return;
        }
        this.scope.loading.set(true);
        this.load.start(() -> new Loaded(mark, this.app.actions()
                .run(new StockQuery().withUnitId(mark.unitId())
                        .withCategoryId(mark.categoryId()))
                .rows()));
    }

    private void loaded(Loaded loaded) {
        this.levels = loaded.rows();
        this.scope.loading.set(false);
        showRows();
    }

    private void loadFailed(Exception caught) {
        this.loadedFor = null;
        this.scope.loading.set(false);
        this.scope.notice.set(caught instanceof ApiException refused ? ApiErrorMessages.of(refused)
                : Messages.stockCountingLevelsFailed());
    }

    private void categoriesLoaded(List<CategoryRow> rows) {
        var collator = Collator.getInstance(Locale.forLanguageTag(this.app.clientLocale()
                .language()));
        var children = new LinkedHashMap<Long, List<CategoryRow>>();
        for (var row : rows) {
            children.computeIfAbsent(row.parentId(), parent -> new ArrayList<>())
                    .add(row);
        }
        var choices = new ArrayList<CategoryChoice>();
        walk(children, null, "", collator, choices, 0);
        this.scope.categories.set(List.copyOf(choices));
    }

    /** The tree from the parent down, each one's children by name; the categories with products are offered. */
    private static void walk(Map<Long, List<CategoryRow>> children, Long parentId, String path, Collator collator,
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

    private void showRows() {
        var s = this.scope;
        var rows = this.levels.stream()
                .map(level -> {
                    var counted = this.counts.get(level.productId());
                    return new CountRow(level.productId(), level.sku(), level.productName(), level.categoryName(),
                            level.quantity(), counted, counted == null ? null : counted - level.quantity());
                })
                .toList();
        s.rows.set(rows);
        s.countedCount.set(this.counts.size());
        var divergent = rows.stream()
                .filter(row -> row.diff != null && row.diff != 0)
                .toList();
        s.divergentCount.set(divergent.size());
        s.balance.set(divergent.stream()
                .mapToInt(row -> row.diff)
                .sum());
        s.canApply.set(!divergent.isEmpty());
    }
}

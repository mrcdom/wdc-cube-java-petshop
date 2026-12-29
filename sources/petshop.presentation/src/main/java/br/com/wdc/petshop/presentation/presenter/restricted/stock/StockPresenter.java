package br.com.wdc.petshop.presentation.presenter.restricted.stock;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.commons.lang.Words;
import br.com.wdc.framework.commons.util.PageCount;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.petshop.api.catalog.CatalogStructs.StockStatus;
import br.com.wdc.petshop.api.profile.ProfileQuery.UnitSummary;
import br.com.wdc.petshop.api.stock.StockQuery;
import br.com.wdc.petshop.api.stock.StockStructs.StockMovementKind;
import br.com.wdc.petshop.api.stock.StockStructs.StockRow;
import br.com.wdc.petshop.i18n.Collation;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.IsoTimes;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockScope.Group;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockScope.Row;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.count.StockCountKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.movement.StockMovementKeys;

/**
 * The stock of the unit being worked in. Its rows (thousands) are read whole and kept here, and the screen gets a page
 * of them (pet shop D40): filtered by the alerts and the search, sorted, grouped by category or supplier (the groups
 * first in the order, their sums over all their rows), all in the address. The figures are the unit's. The movement's
 * and the count's dialogs, over it, tell it of a change; back from them, the list stands.
 */
public class StockPresenter extends AbstractCubePresenter<PetshopApplication, StockScope> {

    /** Rows per page. */
    public static final int PAGE_SIZE = 50;

    private RestrictedPresenter shell;

    /** The unit of the rows at hand (or on their way). */
    private Long loadedFor;

    /** The unit's rows, once they come. */
    private List<StockRow> all;

    private record Loaded(Long unitId, List<StockRow> rows) {
    }

    private final Delivery<Loaded> load = this.<Loaded>delivery(this::loaded, this::loadFailed);

    public StockPresenter(PetshopApplication app) {
        super(app, new StockScope());
        var s = this.scope;
        s.onGroup.bind(this::onGroup);
        s.onAlerts.bind(this::onAlerts);
        s.onSearch.bind(this::onSearch);
        s.onSort.bind(this::onSort);
        s.onPage.bind(this::onPage);
        s.onMove.bind(this::onMove);
        s.onNewMovement.bind(this::onNewMovement);
        s.onCount.bind(this::onCount);
        s.onRefresh.bind(this::onRefresh);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new StockKeys(this.app, intent);
        this.shell = keys.shell();
        if (!this.shell.allowEntry(Section.STOCK, intent)) {
            return false;
        }
        var unitId = this.shell.unitId();
        this.scope.unitName.set(unitNameOf(this.app, unitId));
        show(new StockWhere(keys.group(), keys.alerts(), keys.search(), keys.page(), keys.sort()));
        keys.showInParent(this.scope);
        if (!deepest) {
            keys.withOwner(this);
        }
        if (!Objects.equals(unitId, this.loadedFor)) {
            reload();
        } else if (this.all != null) {
            showPage();
        }
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        var where = where();
        new StockKeys(this.app, intent).withGroup(where.group())
                .withAlerts(where.alerts())
                .withSearch(where.search())
                .withPage(where.page())
                .withSort(where.sort());
    }

    /** The stock changed (a movement, a count): it is read again. */
    public void refresh() {
        reload();
    }

    /** The name of one of the user's units; empty when it is none. */
    public static String unitNameOf(PetshopApplication app, Long unitId) {
        var profile = app.getProfile();
        return profile == null ? ""
                : profile.units()
                        .stream()
                        .filter(unit -> Objects.equals(unit.id(), unitId))
                        .map(UnitSummary::name)
                        .findFirst()
                        .orElse("");
    }

    // :: Events

    private void onGroup(StockGrouping group) {
        var where = where();
        if (group != where.group()) {
            moveTo(new StockWhere(group, where.alerts(), where.search(), 1, where.sort()));
        }
    }

    private void onAlerts(Integer chosen) {
        var alerts = chosen != null && chosen == 1;
        var where = where();
        if (alerts != where.alerts()) {
            moveTo(new StockWhere(where.group(), alerts, where.search(), 1, where.sort()));
        }
    }

    private void onSearch(String text) {
        var search = StockKeys.searchOf(text);
        var where = where();
        if (!search.equals(where.search())) {
            moveTo(new StockWhere(where.group(), where.alerts(), search, 1, where.sort()));
        }
    }

    private void onSort(List<SortTerm<StockSort>> terms) {
        var sort = StockKeys.sortOf(terms);
        var where = where();
        if (!sort.equals(where.sort())) {
            moveTo(new StockWhere(where.group(), where.alerts(), where.search(), 1, sort));
        }
    }

    private void onPage(Integer page) {
        var where = where();
        var to = new PageCount(this.scope.total.get(), PAGE_SIZE).clamp(page == null ? 1 : page);
        if (to != where.page()) {
            moveTo(where.onPage(to));
        }
    }

    private void onMove(Long productId, StockMovementKind kind) {
        if (productId != null) {
            new StockMovementKeys(this.app).withProduct(productId)
                    .withKind(kind)
                    .flip();
        }
    }

    private void onNewMovement() {
        new StockMovementKeys(this.app).flip();
    }

    private void onCount() {
        new StockCountKeys(this.app).flip();
    }

    private void onRefresh() {
        reload();
    }

    // :: State

    private StockWhere where() {
        var s = this.scope;
        var sort = s.sort.get()
                .equals(StockKeys.DEFAULT_SORT) ? List.<SortTerm<StockSort>>of() : s.sort.get();
        return new StockWhere(s.group.get(), Boolean.TRUE.equals(s.alerts.get()), s.search.get(), s.page.get(), sort);
    }

    private void show(StockWhere where) {
        var s = this.scope;
        s.group.set(where.group());
        s.alerts.set(where.alerts());
        s.search.set(where.search());
        s.page.set(where.page());
        s.sort.set(where.sort()
                .isEmpty() ? StockKeys.DEFAULT_SORT : where.sort());
    }

    private void moveTo(StockWhere where) {
        show(where);
        if (this.all != null) {
            showPage();
        }
    }

    // :: Loading

    private void reload() {
        var unitId = this.shell == null ? null : this.shell.unitId();
        this.loadedFor = unitId;
        this.scope.loading.set(true);
        this.load.start(() -> new Loaded(unitId, this.app.actions()
                .run(new StockQuery().withUnitId(unitId))
                .rows()));
    }

    private void loaded(Loaded loaded) {
        var s = this.scope;
        var rows = loaded.rows();
        this.all = rows;
        s.loading.set(false);
        s.error.clear();
        s.productCount.set(rows.size());
        s.totalValue.set(rows.stream()
                .mapToInt(StockRow::value)
                .sum());
        s.alertCount.set((int) rows.stream()
                .filter(row -> row.status() != StockStatus.OK)
                .count());
        s.zeroCount.set((int) rows.stream()
                .filter(row -> row.status() == StockStatus.OUT_OF_STOCK)
                .count());
        var asked = s.page.get();
        showPage();
        // past the last page: the last, the address set right in place
        if (!Objects.equals(asked, s.page.get())) {
            this.app.replaceHistoryEntry();
        }
    }

    private void loadFailed(Exception caught) {
        this.loadedFor = null;
        this.scope.loading.set(false);
        if (caught instanceof ApiException refused && ApiErrorMessages.isTheRequests(refused)) {
            this.scope.error.set(1, ApiErrorMessages.of(refused));
        } else {
            this.scope.error.set(2, Messages.stockLoadFailed());
        }
    }

    /** The list the address asks for, its sums, and the page of it, past the last one the last. */
    private void showPage() {
        var s = this.scope;
        var where = where();
        // the words of the search, folded as the database folds them (framework ADR 0129)
        var search = Words.split(where.search());
        var listed = this.all.stream()
                .filter(row -> !where.alerts() || row.status() != StockStatus.OK)
                .filter(row -> search.isEmpty() || holds(row, search))
                .sorted(order(where))
                .toList();
        s.total.set(listed.size());
        s.sumQuantity.set(listed.stream()
                .mapToInt(StockRow::quantity)
                .sum());
        s.sumShortage.set(listed.stream()
                .mapToInt(StockPresenter::shortageOf)
                .sum());
        s.sumValue.set(listed.stream()
                .mapToInt(StockRow::value)
                .sum());
        var count = new PageCount(listed.size(), PAGE_SIZE);
        var page = count.clamp(where.page());
        s.page.set(page);
        var from = (int) count.offsetOf(page);
        var shown = listed.subList(Math.min(from, listed.size()), Math.min(from + PAGE_SIZE, listed.size()));
        var groupOf = groupOf(where.group());
        s.rows.set(shown.stream()
                .map(row -> rowOf(row, groupOf == null ? null : groupOf.apply(row)))
                .toList());
        var groups = new LinkedHashMap<String, Group>();
        if (groupOf != null) {
            shown.forEach(row -> groups.putIfAbsent(groupOf.apply(row), null));
            for (var name : List.copyOf(groups.keySet())) {
                var members = listed.stream()
                        .filter(row -> name.equals(groupOf.apply(row)))
                        .toList();
                groups.put(name, new Group(name, members.size(), members.stream()
                        .mapToInt(StockRow::quantity)
                        .sum(),
                        members.stream()
                                .mapToInt(StockPresenter::shortageOf)
                                .sum(),
                        members.stream()
                                .mapToInt(StockRow::value)
                                .sum()));
            }
        }
        s.groups.set(List.copyOf(groups.values()));
    }

    /** Each word searched starts a word of the row's SKU, product, category or supplier. */
    private static boolean holds(StockRow row, List<String> search) {
        return Words.matches(String.join(" ", text(row.sku()), text(row.productName()), text(row.categoryName()),
                text(row.supplierName())), search);
    }

    private static String lower(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT);
    }

    private static Function<StockRow, String> groupOf(StockGrouping group) {
        if (group == null) {
            return null;
        }
        return switch (group) {
        case CATEGORY -> row -> row.categoryName() == null ? "" : row.categoryName();
        case SUPPLIER -> row -> row.supplierName() == null ? "" : row.supplierName();
        };
    }

    /** The group's first, then the terms asked, then the product's key. */
    private Comparator<StockRow> order(StockWhere where) {
        var collator = Collation.of(this.app.language());
        Comparator<StockRow> order = (_, _) -> 0;
        var groupOf = groupOf(where.group());
        if (groupOf != null) {
            order = order.thenComparing(groupOf, collator);
        }
        for (var term : where.sort()
                .isEmpty() ? StockKeys.DEFAULT_SORT : where.sort()) {
            var by = by(term.field(), collator);
            order = order.thenComparing(term.descending() ? by.reversed() : by);
        }
        return order.thenComparing(StockRow::productId);
    }

    private static final List<StockStatus> SEVERITY = List.of(StockStatus.OK, StockStatus.LOW, StockStatus.OUT_OF_STOCK);

    private static Comparator<StockRow> by(StockSort field, Comparator<String> collator) {
        return switch (field) {
        case SKU -> Comparator.comparing(row -> lower(row.sku()));
        case PRODUCT_NAME -> Comparator.comparing(row -> text(row.productName()), collator);
        case CATEGORY_NAME -> Comparator.comparing(row -> text(row.categoryName()), collator);
        case SUPPLIER_NAME -> Comparator.comparing(row -> text(row.supplierName()), collator);
        case QUANTITY -> Comparator.comparingInt(StockRow::quantity);
        case MINIMUM -> Comparator.comparingInt(StockRow::minimum);
        case SHORTAGE -> Comparator.comparingInt(StockPresenter::shortageOf);
        case STATUS -> Comparator.comparingInt(row -> SEVERITY.indexOf(row.status()));
        case COST -> Comparator.comparingInt(StockRow::cost);
        case VALUE -> Comparator.comparingInt(StockRow::value);
        case BATCH -> Comparator.comparing(row -> text(row.batch()), collator);
        // never expiring, last
        case EXPIRES -> Comparator.comparing(row -> IsoTimes.day(row.expires()), Comparator.nullsLast(Comparator
                .naturalOrder()));
        };
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }

    static int shortageOf(StockRow row) {
        return Math.max(0, row.minimum() - row.quantity());
    }

    private static Row rowOf(StockRow row, String group) {
        return new Row(row.productId(), row.sku(), row.productName(), row.categoryName(), row.supplierName(), row
                .quantity(), row.minimum(), shortageOf(row), row.status(), row.cost(), row.value(), row.batch(), row
                        .expires(),
                group);
    }
}

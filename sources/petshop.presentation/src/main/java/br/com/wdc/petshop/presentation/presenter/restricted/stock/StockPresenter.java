package br.com.wdc.petshop.presentation.presenter.restricted.stock;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.commons.util.PageCount;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.api.profile.ProfileQuery.UnitSummary;
import br.com.wdc.petshop.api.stock.StockQuery;
import br.com.wdc.petshop.api.stock.StockQuery.StockPage;
import br.com.wdc.petshop.api.stock.StockStructs.StockGrouping;
import br.com.wdc.petshop.api.stock.StockStructs.StockMovementKind;
import br.com.wdc.petshop.api.stock.StockStructs.StockRow;
import br.com.wdc.petshop.api.stock.StockStructs.StockSort;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockScope.Group;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockScope.Row;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.count.StockCountKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.movement.StockMovementKeys;

/**
 * The stock of the unit being worked in, a page at a time (pet shop D40, D75): filtered by the alerts and the search,
 * sorted, grouped by category or supplier (the groups first in the order, their sums over all their rows), all in the
 * address and all asked of the server, which answers the page with its sums. The figures are the unit's. The movement's
 * and the count's dialogs, over it, tell it of a change; back from them, the list stands.
 */
public class StockPresenter extends AbstractCubePresenter<PetshopApplication, StockScope> {

    /** Rows per page. */
    public static final int PAGE_SIZE = 50;

    private RestrictedPresenter shell;

    /** What the page at hand (or on its way) is of: the unit and the list's address. */
    private final Prop<String> loadedFor = state("loadedFor");

    private record Loaded(String signature, StockPage page) {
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
        if (!Objects.equals(signature(), this.loadedFor.get())) {
            reload();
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
        reload();
    }

    /** The unit and the list's address: what a page is of. */
    private String signature() {
        var unitId = this.shell == null ? null : this.shell.unitId();
        return unitId + "|" + where();
    }

    // :: Loading

    private void reload() {
        var unitId = this.shell == null ? null : this.shell.unitId();
        var where = where();
        var signature = signature();
        this.loadedFor.set(signature);
        this.scope.loading.set(true);
        this.load.start(() -> new Loaded(signature, this.app.actions()
                .run(new StockQuery()
                        .withUnitId(unitId)
                        .withAlert(where.alerts() ? Boolean.TRUE : null)
                        .withSearch(where.search()
                                .isEmpty() ? null : where.search())
                        .withGroup(where.group())
                        .withSort(where.sort()
                                .isEmpty() ? StockKeys.DEFAULT_SORT : where.sort())
                        .withPage(where.page() - 1)
                        .withSize(PAGE_SIZE))
                .page()));
    }

    private void loaded(Loaded loaded) {
        if (!Objects.equals(loaded.signature(), signature())) {
            return;
        }
        var s = this.scope;
        var page = loaded.page();
        s.loading.set(false);
        s.error.clear();
        s.productCount.set(page.unit()
                .count());
        s.totalValue.set(page.unit()
                .value());
        s.alertCount.set(page.unit()
                .alerts());
        s.zeroCount.set(page.unit()
                .outOfStock());
        s.total.set(page.listed()
                .count());
        s.sumQuantity.set(Math.toIntExact(page.listed()
                .quantity()));
        s.sumShortage.set(Math.toIntExact(page.listed()
                .shortage()));
        s.sumValue.set(page.listed()
                .value());
        var groupOf = groupOf(s.group.get());
        s.rows.set(page.items()
                .stream()
                .map(row -> rowOf(row, groupOf == null ? null : groupOf.apply(row)))
                .toList());
        s.groups.set(page.groups()
                .stream()
                .map(group -> new Group(group.name(), group.sums()
                        .count(),
                        Math.toIntExact(group.sums()
                                .quantity()),
                        Math.toIntExact(group.sums()
                                .shortage()),
                        group.sums()
                                .value()))
                .toList());
        // past the last page: the last, the address set right in place
        var shown = page.page() + 1;
        if (!Objects.equals(shown, s.page.get())) {
            s.page.set(shown);
            this.loadedFor.set(signature());
            this.app.replaceHistoryEntry();
        }
    }

    private void loadFailed(Exception caught) {
        this.loadedFor.set(null);
        this.scope.loading.set(false);
        if (caught instanceof ApiException refused && ApiErrorMessages.isTheRequests(refused)) {
            this.scope.error.set(1, ApiErrorMessages.of(refused));
        } else {
            this.scope.error.set(2, Messages.stockLoadFailed());
        }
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

    static int shortageOf(StockRow row) {
        return Math.max(0, row.minimum() - row.quantity());
    }

    private static Row rowOf(StockRow row, String group) {
        return new Row(row.productId(), row.sku(), row.productName(), row.categoryName(), row.supplierName(), row
                .quantity(), row.minimum(), shortageOf(row), row.status(), row.cost(), row.value(), row.batch(),
                row
                        .expires(),
                group);
    }
}

package br.com.wdc.petshop.presentation.presenter.restricted.suppliers.list;

import java.util.Objects;

import br.com.wdc.framework.commons.util.PageCount;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.api.supplier.SupplierQuery;
import br.com.wdc.petshop.api.supplier.SupplierQuery.SupplierPage;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierRow;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.TypedText;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.SuppliersPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.SuppliersWhere;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.detail.SupplierDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.list.SupplierListScope.Row;

/**
 * The suppliers' list, by name. The search and the page are the section's ({@link SuppliersPresenter}): the list
 * changes them, hands them back to it and the address follows.
 */
public class SupplierListPresenter extends AbstractCubePresenter<PetshopApplication, SupplierListScope> {

    /** Suppliers per page. */
    public static final int PAGE_SIZE = 25;

    private SuppliersPresenter concept;

    /** Where the page at hand (or on its way) is; {@code null} before the first, or after a failure. */
    private final Prop<SuppliersWhere> loadedFor = state("loadedFor");

    private final Delivery<Loaded> load = this.<Loaded>delivery(this::loaded, this::loadFailed);

    public SupplierListPresenter(PetshopApplication app) {
        super(app, new SupplierListScope());
        var s = this.scope;
        s.onSearch.bind(this::onSearch);
        s.onClearSearch.bind(this::onClearSearch);
        s.onPage.bind(this::onPage);
        s.onRetry.bind(this::onRetry);
        s.onNew.bind(this::onNew);
        s.onOpen.bind(this::onOpen);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new SupplierListKeys(this.app, intent);
        this.concept = keys.concept();
        var where = this.concept.where();
        show(where);
        keys.showInParent(this.scope);
        if (!where.equals(this.loadedFor.get())) {
            reload(where);
        }
        return true;
    }

    // :: Events

    private void onSearch(String text) {
        var search = TypedText.search(text);
        if (!Objects.equals(search, where().search())) {
            moveTo(new SuppliersWhere(search, 1));
        }
    }

    private void onClearSearch() {
        if (where().search() != null || where().page() != 1) {
            moveTo(new SuppliersWhere(null, 1));
        }
    }

    private void onPage(Integer page) {
        var where = where();
        var to = new PageCount(this.scope.total.get(), PAGE_SIZE).clamp(page == null ? 1 : page);
        if (to != where.page()) {
            moveTo(new SuppliersWhere(where.search(), to));
        }
    }

    private void onRetry() {
        reload(where());
    }

    private void onNew() {
        new SupplierDetailKeys(this.app).withSupplier(null)
                .flip();
    }

    /** From the state: the record goes back to the list as it is. */
    private void onOpen(Long supplierId) {
        if (supplierId != null) {
            new SupplierDetailKeys(this.app).withSupplier(supplierId)
                    .flip();
        }
    }

    // :: State

    private SuppliersWhere where() {
        var search = this.scope.search.get();
        return new SuppliersWhere(search.isEmpty() ? null : search, this.scope.page.get());
    }

    private void show(SuppliersWhere where) {
        this.scope.search.set(where.search() == null ? "" : where.search());
        this.scope.page.set(where.page());
    }

    private void moveTo(SuppliersWhere where) {
        show(where);
        this.concept.moveTo(where);
        reload(where);
    }

    // :: Loading

    private record Loaded(SuppliersWhere where, SupplierPage page) {
    }

    private void reload(SuppliersWhere where) {
        this.loadedFor.set(where);
        this.scope.loading.set(true);
        this.load.start(() -> new Loaded(where, this.app.actions()
                .run(new SupplierQuery()
                        .withSearch(where.search())
                        .withPage(where.page() - 1)
                        .withSize(PAGE_SIZE))
                .page()));
    }

    private void loaded(Loaded loaded) {
        var s = this.scope;
        var page = loaded.page();
        s.loading.set(false);
        s.error.clear();
        s.total.set(page.totalItems());
        // past the last page the actions answer the last: the list follows, and the address is set right in place
        var served = page.page() + 1;
        if (served != loaded.where()
                .page() && page.totalItems() > 0) {
            var where = new SuppliersWhere(loaded.where()
                    .search(), served);
            s.page.set(served);
            this.loadedFor.set(where);
            this.concept.moveTo(where);
            this.app.replaceHistoryEntry();
        }
        s.rows.set(page.items()
                .stream()
                .map(SupplierListPresenter::rowOf)
                .toList());
    }

    private void loadFailed(Exception caught) {
        this.loadedFor.set(null);
        this.scope.loading.set(false);
        this.scope.error.set(1, Messages.suppliersListLoadFailed());
    }

    static Row rowOf(SupplierRow row) {
        var contact = row.contacts()
                .isEmpty() ? null
                        : row.contacts()
                                .get(0);
        return new Row(row.id(), row.name(), row.cnpj(), contact == null ? "" : contact.name(), contact == null ? ""
                : contact.phone(), row.leadDays(), row.productCount(), row.openOrders());
    }
}

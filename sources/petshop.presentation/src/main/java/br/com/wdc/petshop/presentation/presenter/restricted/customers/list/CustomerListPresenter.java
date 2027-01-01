package br.com.wdc.petshop.presentation.presenter.restricted.customers.list;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.commons.util.PageCount;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.api.customer.CustomerFacetsGet;
import br.com.wdc.petshop.api.customer.CustomerFacetsGet.CustomerFacets;
import br.com.wdc.petshop.api.customer.CustomerQuery;
import br.com.wdc.petshop.api.customer.CustomerQuery.CustomerPage;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerSituation;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerSort;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.TypedText;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.CustomersKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.CustomersPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.CustomersWhere;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.list.CustomerListScope.Row;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.list.CustomerListScope.SituationCount;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.list.CustomerListScope.UnitChoice;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.list.newcustomer.CustomerNewKeys;

/**
 * The customers' list. The filters, the page and the order are the section's ({@link CustomersPresenter}): the list
 * changes them, hands them back to it and the address follows (a list has no parameter of its own). Beside the page,
 * each filter's counts under the other filters, asked for only when the filters change; a failure of the counts drops
 * them, never the page. Opening and closing the registration dialog over the list reloads nothing.
 */
public class CustomerListPresenter extends AbstractCubePresenter<PetshopApplication, CustomerListScope> {

    /** Rows per page. */
    public static final int PAGE_SIZE = 25;

    private CustomersPresenter concept;

    /** Where the page at hand (or on its way) is; {@code null} before the first, or after a failure. */
    private final Prop<CustomersWhere> loadedFor = state("loadedFor");

    /** The filters whose counts are at hand (or on their way). */
    private final Prop<CustomersWhere> facetsFor = state("facetsFor");

    /** The rows of the page at hand, which the record opens with before its customer comes. */
    private List<CustomerRow> rawRows = List.of();

    private final Delivery<Loaded> load = this.<Loaded>delivery(this::loaded, this::loadFailed);

    private final Delivery<CustomerFacets> facets = this.<CustomerFacets>delivery(this::facetsLoaded,
            this::facetsFailed)
            .complementary();

    public CustomerListPresenter(PetshopApplication app) {
        super(app, new CustomerListScope());
        var s = this.scope;
        s.onSearch.bind(this::onSearch);
        s.onSituation.bind(this::onSituation);
        s.onUnit.bind(this::onUnit);
        s.onSort.bind(this::onSort);
        s.onPage.bind(this::onPage);
        s.onClearFilters.bind(this::onClearFilters);
        s.onRetry.bind(this::onRetry);
        s.onNew.bind(this::onNew);
        s.onOpen.bind(this::onOpen);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new CustomerListKeys(this.app, intent);
        this.concept = keys.concept();
        if (initialization) {
            var profile = this.app.getProfile();
            this.scope.canCreate.set(profile != null && CustomerStructs.WRITERS.contains(profile.profile()));
        }
        var where = this.concept.where();
        show(where);
        keys.showInParent(this.scope);
        // the same list as the one at hand: the dialog over it opened or closed
        if (!where.equals(this.loadedFor.get())) {
            reload(where);
        }
        return true;
    }

    // :: Events

    private void onSearch(String text) {
        var search = TypedText.search(text);
        var where = where();
        if (!Objects.equals(search, where.search())) {
            moveTo(new CustomersWhere(search, where.situation(), where.unit(), 1, where.sort()));
        }
    }

    private void onSituation(CustomerSituation situation) {
        var where = where();
        if (situation != where.situation()) {
            moveTo(new CustomersWhere(where.search(), situation, where.unit(), 1, where.sort()));
        }
    }

    private void onUnit(Long unit) {
        var chosen = unit != null && unit > 0 ? unit : null;
        var where = where();
        if (!Objects.equals(chosen, where.unit())) {
            moveTo(new CustomersWhere(where.search(), where.situation(), chosen, 1, where.sort()));
        }
    }

    /** A new order goes back to the first page. */
    private void onSort(List<SortTerm<CustomerSort>> terms) {
        var sort = CustomersKeys.sortOf(terms);
        var where = where();
        if (!sort.equals(where.sort())) {
            moveTo(new CustomersWhere(where.search(), where.situation(), where.unit(), 1, sort));
        }
    }

    private void onPage(Integer page) {
        var where = where();
        var to = new PageCount(this.scope.total.get(), PAGE_SIZE).clamp(page == null ? 1 : page);
        if (to != where.page()) {
            moveTo(where.onPage(to));
        }
    }

    private void onClearFilters() {
        var where = where();
        if (where.filtered()) {
            moveTo(new CustomersWhere(null, null, null, 1, where.sort()));
        }
    }

    private void onRetry() {
        this.facetsFor.set(null);
        reload(where());
    }

    private void onNew() {
        new CustomerNewKeys(this.app).flip();
    }

    /** From the state: the record goes back to the list as it is. */
    private void onOpen(Long customerId) {
        var row = this.rawRows.stream()
                .filter(each -> Objects.equals(each.id(), customerId))
                .findFirst()
                .orElse(null);
        if (row == null) {
            return;
        }
        new CustomerDetailKeys(this.app).withCustomer(customerId)
                .withRow(row)
                .flip();
    }

    // :: State

    private CustomersWhere where() {
        var s = this.scope;
        var search = s.search.get();
        return new CustomersWhere(search.isEmpty() ? null : search, s.situation.get(), s.unit.get(), s.page.get(),
                s.sort.get());
    }

    private void show(CustomersWhere where) {
        var s = this.scope;
        s.search.set(where.search() == null ? "" : where.search());
        s.situation.set(where.situation());
        s.unit.set(where.unit());
        s.page.set(where.page());
        s.sort.set(where.sort());
    }

    /** The same place: the state, handed back to the section (the address follows the action), and the new page. */
    private void moveTo(CustomersWhere where) {
        show(where);
        this.concept.moveTo(where);
        reload(where);
    }

    // :: Loading

    private record Loaded(CustomersWhere where, CustomerPage page) {
    }

    private void reload(CustomersWhere where) {
        reloadFacets(where);
        this.loadedFor.set(where);
        this.scope.loading.set(true);
        this.load.start(() -> new Loaded(where, this.app.actions()
                .run(new CustomerQuery()
                        .withSearch(where.search())
                        .withSituation(where.situation())
                        .withUnitId(where.unit())
                        .withSort(where.sort())
                        .withPage(where.page() - 1)
                        .withSize(PAGE_SIZE))
                .page()));
    }

    /** Asks for the filters' counts, unless those are at hand or on their way. */
    private void reloadFacets(CustomersWhere where) {
        var filters = new CustomersWhere(where.search(), where.situation(), where.unit(), 1, List.of());
        if (filters.equals(this.facetsFor.get())) {
            return;
        }
        this.facetsFor.set(filters);
        this.facets.start(() -> this.app.actions()
                .run(new CustomerFacetsGet()
                        .withSearch(where.search())
                        .withSituation(where.situation())
                        .withUnitId(where.unit()))
                .facets());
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
            var where = loaded.where()
                    .onPage(served);
            s.page.set(served);
            this.loadedFor.set(where);
            this.concept.moveTo(where);
            this.app.replaceHistoryEntry();
        }
        this.rawRows = page.items();
        s.rows.set(page.items()
                .stream()
                .map(CustomerListPresenter::rowOf)
                .toList());
    }

    private void loadFailed(Exception caught) {
        this.loadedFor.set(null);
        this.scope.loading.set(false);
        this.scope.error.set(1, Messages.customersListLoadFailed(ApiErrorMessages.reasonOf(caught)));
    }

    private void facetsLoaded(CustomerFacets facets) {
        this.scope.situationCounts.set(facets.situations()
                .stream()
                .map(each -> new SituationCount(each.situation(), each.count()))
                .toList());
        this.scope.units.set(facets.units()
                .stream()
                .map(each -> new UnitChoice(each.id(), each.name(), each.count()))
                .toList());
    }

    /** The counts are dropped; the units offered stay, without theirs. */
    private void facetsFailed(Exception caught) {
        this.facetsFor.set(null);
        this.scope.situationCounts.set(List.of());
        this.scope.units.set(this.scope.units.get()
                .stream()
                .map(unit -> new UnitChoice(unit.id, unit.name, null))
                .toList());
    }

    private static Row rowOf(CustomerRow row) {
        return new Row(row.id(), row.name(), row.cpf(), row.phones()
                .isEmpty() ? ""
                        : row.phones()
                                .get(0),
                row.email(), row.unitName(), row.petCount(), row.situation(), row.balance(), row.createdAt());
    }
}

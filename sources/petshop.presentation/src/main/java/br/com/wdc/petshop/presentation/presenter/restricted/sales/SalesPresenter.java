package br.com.wdc.petshop.presentation.presenter.restricted.sales;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.commons.util.PageCount;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Download;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.api.sale.SaleExport;
import br.com.wdc.petshop.api.sale.SaleQuery;
import br.com.wdc.petshop.api.sale.SaleQuery.SalesPage;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.api.sale.SaleStructs.PaymentMethod;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleSort;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleSummary;
import br.com.wdc.petshop.api.user.UserQuery;
import br.com.wdc.petshop.api.user.UserQuery.UserRow;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.component.periodpicker.Period;
import br.com.wdc.petshop.presentation.component.periodpicker.PeriodPickerPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.sales.SalesScope.Row;
import br.com.wdc.petshop.presentation.presenter.restricted.sales.SalesScope.SellerOption;
import br.com.wdc.petshop.presentation.presenter.restricted.sales.detail.SaleDetailKeys;

/**
 * The sales of the unit being worked in: the list on the server, its period, seller, method, page and order in the
 * address, a sale in a dialog over it, and the CSV export (the file built here, saved by the view). The sellers are the
 * staff of the unit who sell (managers, receptionists and cashiers), read once.
 */
public class SalesPresenter extends AbstractCubePresenter<PetshopApplication, SalesScope> {

    /** Sales per page. */
    public static final int PAGE_SIZE = 25;

    /** The profiles that sell. */
    public static final Set<Profile> SELLER_PROFILES = SaleStructs.SELLERS;

    private final PeriodPickerPresenter picker;

    private RestrictedPresenter shell;

    /** What the page at hand (or on its way) is for: the unit, the list's place and the day. */
    private final Prop<Signature> loadedFor = state("loadedFor");

    /** The staff, once they come; the sellers are the unit's. */
    private List<UserRow> users;

    private record Signature(Long unitId, SalesWhere where, LocalDate day) {
    }

    private record Loaded(Signature signature, SalesPage page) {
    }

    private final Delivery<Loaded> load = this.<Loaded>delivery(this::loaded, this::loadFailed);

    private final Delivery<List<UserRow>> staff = this.<List<UserRow>>delivery(this::staffLoaded, _ -> {
        // without them, the filter offers every seller alone: the screen goes on
    })
            .complementary();

    private final Delivery<SalesExportFile> exporting = this.<SalesExportFile>delivery(this::exported,
            this::exportFailed);

    private record SalesExportFile(String name, byte[] content, int count, int total) {
    }

    public SalesPresenter(PetshopApplication app) {
        super(app, new SalesScope());
        this.picker = new PeriodPickerPresenter(this, this::onPeriod);
        this.picker.setCaption(Messages.salesPeriod());
        var s = this.scope;
        s.periodPicker.set(this.picker.scope);
        s.methods.set(List.of(PaymentMethod.values()));
        s.onSeller.bind(this::onSeller);
        s.onMethod.bind(this::onMethod);
        s.onSort.bind(this::onSort);
        s.onPage.bind(this::onPage);
        s.onOpen.bind(this::onOpen);
        s.onExport.bind(this::onExport);
        s.onRetry.bind(this::onRetry);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new SalesKeys(this.app, intent);
        this.shell = keys.shell();
        if (!this.shell.allowEntry(Section.SALES, intent)) {
            return false;
        }
        show(new SalesWhere(keys.period(), keys.seller(), keys.method(), keys.page(), keys.sort()));
        keys.showInParent(this.scope);
        if (!deepest) {
            keys.withOwner(this);
        }
        if (this.users != null) {
            showSellers();
        }
        // the same list (back from a sale): nothing to fetch
        var signature = signature();
        if (!signature.equals(this.loadedFor.get())) {
            reload(signature);
        }
        if (initialization) {
            this.staff.start(() -> this.app.actions()
                    .run(new UserQuery())
                    .users());
        }
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        var where = where();
        new SalesKeys(this.app, intent).withPeriod(where.period())
                .withSeller(where.seller())
                .withMethod(where.method())
                .withPage(where.page())
                .withSort(where.sort());
    }

    /** A sale changed (cancelled in its dialog): the page is read again. */
    public void refresh() {
        reload(signature());
    }

    // :: Events

    private void onPeriod(Period period) {
        var where = where();
        moveTo(new SalesWhere(period, where.seller(), where.method(), 1, where.sort()));
    }

    private void onSeller(Long sellerId) {
        var seller = sellerId == null || sellerId <= 0 ? null : sellerId;
        var where = where();
        if (!Objects.equals(seller, where.seller()) && (seller == null || this.scope.sellers.get()
                .stream()
                .anyMatch(option -> Objects.equals(option.id, seller)))) {
            moveTo(new SalesWhere(where.period(), seller, where.method(), 1, where.sort()));
        }
    }

    private void onMethod(PaymentMethod method) {
        var where = where();
        if (method != where.method()) {
            moveTo(new SalesWhere(where.period(), where.seller(), method, 1, where.sort()));
        }
    }

    private void onSort(List<SortTerm<SaleSort>> terms) {
        var sort = SalesKeys.sortOf(terms);
        var where = where();
        if (!sort.equals(where.sort())) {
            moveTo(new SalesWhere(where.period(), where.seller(), where.method(), 1, sort));
        }
    }

    private void onPage(Integer page) {
        var where = where();
        var to = new PageCount(this.scope.total.get(), PAGE_SIZE).clamp(page == null ? 1 : page);
        if (to != where.page()) {
            moveTo(where.onPage(to));
        }
    }

    private void onOpen(Long saleId) {
        if (saleId != null) {
            new SaleDetailKeys(this.app).withSale(saleId)
                    .flip();
        }
    }

    private void onRetry() {
        reload(signature());
    }

    /** Every sale of the query, read off the turn, made into the CSV the view saves. */
    private void onExport() {
        if (Boolean.TRUE.equals(this.scope.exporting.get())) {
            return;
        }
        var where = where();
        var unitId = unitId();
        var language = this.app.language();
        var name = Messages.salesCsvFile(where.period()
                .code())
                .in(language);
        this.scope.exporting.set(true);
        this.scope.exportNote.set(null);
        this.exporting.start(() -> {
            var rows = this.app.actions()
                    .run(new SaleExport()
                            .withUnitId(unitId)
                            .withPeriod(where.period().sale())
                            .withSellerId(where.seller())
                            .withMethod(where.method())
                            .withSort(sortOf(where)))
                    .rows();
            return new SalesExportFile(name, SalesCsv.of(rows.items(), language), rows.items()
                    .size(), rows.total());
        });
    }

    // :: State

    private SalesWhere where() {
        var s = this.scope;
        var sort = s.sort.get()
                .equals(SalesKeys.DEFAULT_SORT) ? List.<SortTerm<SaleSort>>of() : s.sort.get();
        return new SalesWhere(s.period.get(), s.seller.get(), s.method.get(), s.page.get(), sort);
    }

    private void show(SalesWhere where) {
        var s = this.scope;
        s.period.set(where.period());
        this.picker.show(where.period());
        s.seller.set(where.seller());
        s.method.set(where.method());
        s.page.set(where.page());
        s.sort.set(where.sort()
                .isEmpty() ? SalesKeys.DEFAULT_SORT : where.sort());
    }

    private void moveTo(SalesWhere where) {
        show(where);
        reload(signature());
    }

    private Long unitId() {
        return this.shell == null ? null : this.shell.unitId();
    }

    private Signature signature() {
        return new Signature(unitId(), where(), this.app.today());
    }

    private static List<SortTerm<SaleSort>> sortOf(SalesWhere where) {
        return where.sort()
                .isEmpty() ? SalesKeys.DEFAULT_SORT : where.sort();
    }

    // :: Loading

    private void reload(Signature signature) {
        this.loadedFor.set(signature);
        this.scope.loading.set(true);
        var where = signature.where();
        this.load.start(() -> new Loaded(signature, this.app.actions()
                .run(new SaleQuery()
                        .withUnitId(signature.unitId())
                        .withPeriod(where.period().sale())
                        .withSellerId(where.seller())
                        .withMethod(where.method())
                        .withSort(sortOf(where))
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
        s.sum.set(page.sum());
        // past the last page the actions answer the last: the list follows, and the address is set right in place
        var served = page.page() + 1;
        if (served != loaded.signature()
                .where()
                .page() && page.totalItems() > 0) {
            this.app.replaceHistoryEntry();
            s.page.set(served);
            this.loadedFor.set(signature());
        }
        s.rows.set(page.items()
                .stream()
                .map(SalesPresenter::rowOf)
                .toList());
    }

    private void loadFailed(Exception caught) {
        this.loadedFor.set(null);
        this.scope.loading.set(false);
        if (caught instanceof ApiException refused && ApiErrorMessages.isTheRequests(refused)) {
            this.scope.error.set(1, ApiErrorMessages.of(refused));
        } else {
            this.scope.error.set(2, PetshopApplication.unexpectedError(caught));
        }
    }

    private void staffLoaded(List<UserRow> users) {
        this.users = users;
        // a seller in the address who is not the unit's: the filter leaves, the address set right in place
        if (showSellers()) {
            this.app.replaceHistoryEntry();
            var where = where();
            show(new SalesWhere(where.period(), null, where.method(), 1, where.sort()));
            reload(signature());
        }
    }

    /** The unit's sellers; whether the filter's seller is not among them. */
    private boolean showSellers() {
        var unitId = unitId();
        var sellers = this.users.stream()
                .filter(user -> SELLER_PROFILES.contains(user.profile()) && user.unitIds()
                        .contains(unitId))
                .map(user -> new SellerOption(user.id(), user.name()))
                .toList();
        this.scope.sellers.set(sellers);
        var seller = this.scope.seller.get();
        return seller != null && sellers.stream()
                .noneMatch(option -> Objects.equals(option.id, seller));
    }

    private void exported(SalesExportFile file) {
        this.scope.exporting.set(false);
        this.scope.export.set(Download.of(file.name(), "text/csv;charset=utf-8", file.content()));
        this.scope.exportNote.set(file.total() > file.count() ? Messages.salesExportPartial(file.count(),
                file.total()) : Messages.salesExportDone(file.count()));
    }

    private void exportFailed(Exception caught) {
        this.scope.exporting.set(false);
        this.scope.exportNote.set(Messages.salesExportFailed(caught instanceof ApiException refused ? ApiErrorMessages
                .of(refused) : PetshopApplication.unexpectedError(caught)));
    }

    static Row rowOf(SaleSummary sale) {
        var installments = sale.payments()
                .stream()
                .mapToInt(payment -> payment.installments() == null ? 1 : payment.installments())
                .max()
                .orElse(1);
        return new Row(sale.id(), sale.at(), sale.customerName(), sale.sellerName(), sale.itemCount(), sale.methods(),
                installments, sale.status(), sale.total());
    }
}

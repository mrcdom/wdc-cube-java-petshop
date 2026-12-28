package br.com.wdc.petshop.presentation.presenter.restricted.pos;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductRow;
import br.com.wdc.petshop.api.catalog.ProductQuery;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.api.sale.SaleCreate;
import br.com.wdc.petshop.api.sale.SaleCreate.NewSale;
import br.com.wdc.petshop.api.sale.SaleGet;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleDetail;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleItemInput;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleItemKind;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleStatus;
import br.com.wdc.petshop.api.sale.SaleUpdate;
import br.com.wdc.petshop.api.sale.SaleUpdate.CustomerChoice;
import br.com.wdc.petshop.api.sale.SaleUpdate.SaleChanges;
import br.com.wdc.petshop.api.service.ServiceQuery;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceCategory;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceRow;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.component.customerpicker.CustomerPickerPresenter;
import br.com.wdc.petshop.presentation.component.customerpicker.CustomerPickerScope.CustomerOption;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.PosScope.Hit;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.PosScope.Line;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.PosScope.Shortcut;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.payment.PosPaymentKeys;

/**
 * The point of sale. The cart is a draft on the server, made with its first item; the address carries its number
 * alone, so a reload reopens the cart as it was. Each change sends the whole list of items (the price is the catalog's,
 * on the server), in the turn of the event, and shows the draft as it came back. The search finds products (with the
 * unit's stock) and counter services; the shortcuts are the counter services, one of each category first.
 */
public class PosPresenter extends AbstractCubePresenter<PetshopApplication, PosScope> {

    /** The fewest letters a search takes. */
    public static final int MIN_SEARCH = 2;

    /** How many products a search brings. */
    public static final int SEARCH_SIZE = 25;

    /** How many shortcuts there are. */
    public static final int SHORTCUT_COUNT = 8;

    /** The largest quantity of an item. */
    public static final int MAX_QUANTITY = 999;

    /** The sizes the services are priced at, from the smallest. */
    
    /** The services' category sold elsewhere (boarding has its own flow). */
    static final ServiceCategory NOT_AT_THE_COUNTER = ServiceCategory.BOARDING;

    private final CustomerPickerPresenter customerPicker;

    private RestrictedPresenter shell;

    /** The draft whose cart is at hand (or on its way); {@code null}: the empty cart. */
    private Long loadedSale;

    /** The catalog of services, once it comes. */
    private List<ServiceRow> services = List.of();

    private record Found(String text, List<ProductRow> products) {
    }

    private final Delivery<SaleDetail> cart = this.<SaleDetail>delivery(this::cartLoaded, this::cartFailed);

    private final Delivery<List<ServiceRow>> catalog = this.<List<ServiceRow>>delivery(this::servicesLoaded,
            _ -> {
                // without the services, the point of sale goes on with products alone
            })
            .complementary();

    private final Delivery<Found> search = this.<Found>delivery(this::searched, this::searchFailed)
            .complementary();

    public PosPresenter(PetshopApplication app) {
        super(app, new PosScope());
        this.customerPicker = new CustomerPickerPresenter(this, new CustomerPickerPresenter.Handlers(
                this::onPickCustomer, this::onClearCustomer, () -> null));
        var s = this.scope;
        s.customerPicker.set(this.customerPicker.scope);
        s.onSearch.bind(this::onSearch);
        s.onAddHit.bind(this::onAddHit);
        s.onAddFirst.bind(this::onAddFirst);
        s.onAddShortcut.bind(this::onAddShortcut);
        s.onSize.bind(this::onSize);
        s.onEditLine.bind(this::onEditLine);
        s.onRemoveLine.bind(this::onRemoveLine);
        s.onDiscard.bind(this::onDiscard);
        s.onCheckout.bind(this::onCheckout);
        s.onRetry.bind(this::onRetry);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new PosKeys(this.app, intent);
        this.shell = keys.shell();
        if (!this.shell.allowEntry(Section.POS, intent)) {
            return false;
        }
        if (initialization) {
            this.catalog.start(() -> this.app.actions()
                    .run(new ServiceQuery())
                    .services());
        }
        var saleId = keys.sale();
        this.scope.sale.set(saleId);
        if (saleId == null) {
            if (this.loadedSale != null) {
                this.cart.cancel();
                showEmpty(false);
            }
        } else if (!saleId.equals(this.loadedSale)) {
            loadCart(saleId);
        }
        keys.showInParent(this.scope);
        if (!deepest) {
            keys.withOwner(this);
        }
        enable();
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new PosKeys(this.app, intent).withSale(this.scope.sale.get());
    }

    /** The payment tells of a sale paid: the point of sale goes back to an empty cart. */
    public void paid(long saleId) {
        var sale = this.scope.sale.get();
        if (sale != null && sale != saleId) {
            return;
        }
        this.cart.cancel();
        this.scope.sale.set(null);
        showEmpty(false);
    }

    /** The unit being worked in. */
    public Long unitId() {
        return this.shell == null ? null : this.shell.unitId();
    }

    // :: The search

    private void onSearch(String typed) {
        var text = typed == null ? "" : typed.trim();
        if (text.length() < MIN_SEARCH) {
            this.search.cancel();
            show(text, List.of());
            return;
        }
        var unitId = unitId();
        this.scope.searching.set(true);
        this.search.start(() -> new Found(text, products(unitId, text)));
    }

    private void onAddHit(String key) {
        this.scope.results.get()
                .stream()
                .filter(hit -> Objects.equals(hit.key, key))
                .findFirst()
                .ifPresent(this::add);
    }

    /**
     * Enter in the search. A barcode reader types and hits Enter before the pause that searches: when the results are
     * not the text's, it searches now, in the event's turn, then adds the first available.
     */
    private void onAddFirst(String typed) {
        var text = typed == null ? "" : typed.trim();
        if (text.length() < MIN_SEARCH) {
            return;
        }
        if (!text.equals(this.scope.searched.get())) {
            this.search.cancel();
            try {
                show(text, products(unitId(), text));
            } catch (ApiException refused) {
                searchFailed(refused);
                return;
            }
        }
        this.scope.results.get()
                .stream()
                .filter(hit -> Boolean.TRUE.equals(hit.available))
                .findFirst()
                .ifPresent(this::add);
    }

    private void onAddShortcut(Long serviceId) {
        this.services.stream()
                .filter(service -> Objects.equals(service.id(), serviceId))
                .findFirst()
                .ifPresent(service -> add(serviceHitOf(service, this.scope.size.get())));
    }

    private void onSize(AnimalSize size) {
        if (size == null || size == this.scope.size.get()) {
            return;
        }
        this.scope.size.set(size);
        this.scope.shortcuts.set(shortcutsOf(this.services, size));
        this.scope.results.set(this.scope.results.get()
                .stream()
                .map(hit -> hit.kind != SaleItemKind.SERVICE ? hit
                        : this.services.stream()
                                .filter(service -> Objects.equals(service.id(), hit.refId))
                                .findFirst()
                                .map(service -> serviceHitOf(service, size))
                                .orElse(hit))
                .toList());
    }

    private List<ProductRow> products(Long unitId, String text) {
        return this.app.actions()
                .run(new ProductQuery().withUnitId(unitId)
                        .withSearch(text)
                        .withActive(true)
                        .withSize(SEARCH_SIZE))
                .page()
                .items();
    }

    private void searched(Found found) {
        show(found.text(), found.products());
    }

    private void searchFailed(Exception caught) {
        this.scope.searching.set(false);
        this.scope.searched.set("");
        this.scope.results.set(List.of());
        this.scope.notice.set(Messages.posSearchFailed(ApiErrorMessages.reasonOf(caught)));
    }

    /** The results of {@code text}: the products (the exact barcode first), then the counter services. */
    private void show(String text, List<ProductRow> products) {
        this.scope.searching.set(false);
        this.scope.searched.set(text);
        if (text.length() < MIN_SEARCH) {
            this.scope.results.set(List.of());
            return;
        }
        var hits = new ArrayList<Hit>();
        products.stream()
                .sorted((a, b) -> Boolean.compare(text.equals(b.ean()), text.equals(a.ean())))
                .map(PosPresenter::productHitOf)
                .forEach(hits::add);
        var wanted = plain(text);
        this.services.stream()
                .filter(service -> atTheCounter(service) && plain(service.name()).contains(wanted))
                .map(service -> serviceHitOf(service, this.scope.size.get()))
                .forEach(hits::add);
        this.scope.results.set(List.copyOf(hits));
    }

    private void servicesLoaded(List<ServiceRow> services) {
        this.services = services;
        this.scope.shortcuts.set(shortcutsOf(services, this.scope.size.get()));
    }

    // :: The cart

    /** A product already in the cart adds one; a service too, at the same price; anything else goes at the end. */
    private void add(Hit hit) {
        if (!Boolean.TRUE.equals(hit.available)) {
            this.scope.notice.set(Messages.posOutOfStock(hit.name));
            return;
        }
        var items = new ArrayList<>(itemsOf(this.scope.lines.get()));
        var lines = this.scope.lines.get();
        var index = -1;
        for (var i = 0; i < lines.size(); i++) {
            var line = lines.get(i);
            if (line.kind.equals(hit.kind) && Objects.equals(line.refId, hit.refId) && (hit.kind == SaleItemKind.PRODUCT
                    || Objects.equals(line.price, hit.price))) {
                index = i;
                break;
            }
        }
        if (index >= 0) {
            var item = items.get(index);
            items.set(index, new SaleItemInput(item.kind(), item.refId(), Math.min(item.quantity() + 1, MAX_QUANTITY),
                    item.discount(), null));
        } else {
            items.add(new SaleItemInput(hit.kind, hit.refId, 1, 0, hit.kind == SaleItemKind.SERVICE ? this.scope.size.get()
                    : null));
        }
        save(items);
    }

    /** An item's quantity (1 to {@value #MAX_QUANTITY}) and discount (in cents, not over the item's value). */
    private void onEditLine(String key, Integer quantity, Integer discount) {
        var lines = this.scope.lines.get();
        var line = lines.stream()
                .filter(each -> Objects.equals(each.key, key))
                .findFirst()
                .orElse(null);
        if (line == null) {
            return;
        }
        var qty = Math.min(Math.max(1, quantity == null ? 1 : quantity), MAX_QUANTITY);
        var off = Math.max(0, discount == null ? 0 : discount);
        if (off > line.price * qty) {
            this.scope.notice.set(Messages.posDiscountTooBig(line.name));
            // the grid gets back what stands: the line edited, drawn again
            this.scope.lines.set(lines.stream()
                    .map(each -> each == line ? copyOf(line) : each)
                    .toList());
            return;
        }
        var items = new ArrayList<>(itemsOf(lines));
        var index = lines.indexOf(line);
        var item = items.get(index);
        items.set(index, new SaleItemInput(item.kind(), item.refId(), qty, off, null));
        save(items);
    }

    private void onRemoveLine(String key) {
        var lines = this.scope.lines.get();
        var items = new ArrayList<SaleItemInput>();
        for (var i = 0; i < lines.size(); i++) {
            if (!Objects.equals(lines.get(i).key, key)) {
                items.add(itemsOf(List.of(lines.get(i)))
                        .get(0));
            }
        }
        if (items.size() != lines.size()) {
            save(items);
        }
    }

    private void onPickCustomer(Long customerId) {
        var saleId = this.scope.sale.get();
        if (saleId == null) {
            // the customer goes with the draft, on the first item; meanwhile the header shows the choice
            var selected = this.customerPicker.scope.selected.get();
            this.scope.customerName.set(selected == null ? "" : selected.name);
            return;
        }
        change(() -> this.app.actions()
                .run(new SaleUpdate().withSaleId(saleId)
                        .withChanges(new SaleChanges(null, null, new CustomerChoice(customerId))))
                .sale());
    }

    private void onClearCustomer() {
        this.scope.customerName.set("");
        var saleId = this.scope.sale.get();
        if (saleId != null) {
            change(() -> this.app.actions()
                    .run(new SaleUpdate().withSaleId(saleId)
                            .withChanges(new SaleChanges(null, null, new CustomerChoice(null))))
                    .sale());
        }
    }

    /** Asks first: the items of the cart are lost. */
    private void onDiscard() {
        this.app.getDialogs()
                .confirm(this, Messages.posDiscardText(), Messages.posDiscardTitle(), yes -> {
                    if (yes) {
                        discard();
                    }
                });
    }

    private void discard() {
        var saleId = this.scope.sale.get();
        if (saleId != null) {
            try {
                this.app.actions()
                        .run(new SaleUpdate().withSaleId(saleId)
                                .withChanges(new SaleChanges(SaleStatus.CANCELLED, null, null)));
            } catch (ApiException refused) {
                if (!ApiErrorMessages.isTheRequests(refused)) {
                    throw refused;
                }
                this.scope.notice.set(Messages.posDiscardFailed(ApiErrorMessages.of(refused)));
                return;
            }
        }
        this.cart.cancel();
        this.scope.sale.set(null);
        showEmpty(false);
    }

    private void onCheckout() {
        if (Boolean.TRUE.equals(this.scope.canCheckout.get())) {
            new PosPaymentKeys(this.app).flip();
        }
    }

    private void onRetry() {
        var saleId = this.scope.sale.get();
        if (saleId != null) {
            loadCart(saleId);
        }
    }

    /** Saves the items; with no draft yet, opens it first (its number goes to the address, in place of the empty cart). */
    private void save(List<SaleItemInput> items) {
        change(() -> {
            var saleId = this.scope.sale.get();
            if (saleId == null) {
                var selected = this.customerPicker.selectedId();
                var created = this.app.actions()
                        .run(new SaleCreate().withSale(new NewSale(unitId(), selected)))
                        .sale();
                saleId = created.sale()
                        .id();
                // the cart now has a number: a reload comes back to it, Back skips the empty cart
                this.app.replaceHistoryEntry();
                this.scope.sale.set(saleId);
                this.loadedSale = saleId;
            }
            return this.app.actions()
                    .run(new SaleUpdate().withSaleId(saleId)
                            .withChanges(new SaleChanges(null, List.copyOf(items), null)))
                    .sale();
        });
    }

    private interface Change {
        SaleDetail run();
    }

    /** A change of the draft: shows the draft as it came back, or why it was refused. */
    private void change(Change request) {
        this.scope.notice.set(null);
        try {
            showLoaded(request.run());
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            this.scope.notice.set(ApiErrorMessages.of(refused));
        }
        enable();
    }

    // :: Loading

    private void loadCart(long saleId) {
        this.loadedSale = saleId;
        this.scope.loading.set(true);
        this.scope.error.clear();
        this.cart.start(() -> this.app.actions()
                .run(new SaleGet().withSaleId(saleId))
                .sale());
    }

    private void cartLoaded(SaleDetail detail) {
        if (!Objects.equals(detail.sale()
                .id(), this.scope.sale.get())) {
            return;
        }
        showLoaded(detail);
        enable();
    }

    private void cartFailed(Exception caught) {
        this.loadedSale = null;
        this.scope.loading.set(false);
        this.scope.error.set(1, caught instanceof ApiException refused ? ApiErrorMessages.of(refused)
                : PetshopApplication.unexpectedError(caught));
        enable();
    }

    private void showLoaded(SaleDetail detail) {
        var s = this.scope;
        var sale = detail.sale();
        s.loading.set(false);
        if (sale.status() != SaleStatus.DRAFT) {
            // an old address, or another tab: the sale left the point of sale; the address loses its number
            s.notice.set(Messages.posAlreadyClosed(sale.id(), statusOf(sale.status())));
            this.app.replaceHistoryEntry();
            s.sale.set(null);
            showEmpty(true);
            return;
        }
        var lines = new ArrayList<Line>();
        for (var i = 0; i < detail.items()
                .size(); i++) {
            var item = detail.items()
                    .get(i);
            lines.add(new Line(String.valueOf(i), item.kind(), item.refId(), item.name(), item.quantity(), item
                    .price(), item.discount(), item.subtotal()));
        }
        s.lines.set(List.copyOf(lines));
        s.total.set(sale.total());
        s.customerName.set(sale.customerName());
        this.customerPicker.show(sale.customerId() == null ? null
                : new CustomerOption(sale.customerId(), sale.customerName(), "", ""));
        this.loadedSale = sale.id();
    }

    /** The empty cart, with no customer; the notice stays when asked. */
    private void showEmpty(boolean keepNotice) {
        var s = this.scope;
        s.lines.set(List.of());
        s.total.set(0);
        s.customerName.set("");
        s.loading.set(false);
        s.error.clear();
        if (!keepNotice) {
            s.notice.set(null);
        }
        this.customerPicker.show(null);
        this.loadedSale = null;
        enable();
    }

    private void enable() {
        var s = this.scope;
        s.canCheckout.set(s.sale.get() != null && !s.lines.get()
                .isEmpty() && !s.busy.get() && !s.loading.get());
    }

    // :: The lines

    static List<SaleItemInput> itemsOf(List<Line> lines) {
        return lines.stream()
                .map(line -> new SaleItemInput(line.kind, line.refId, line.quantity, line.discount, null))
                .toList();
    }

    private static Line copyOf(Line line) {
        return new Line(line.key, line.kind, line.refId, line.name, line.quantity, line.price, line.discount,
                line.subtotal);
    }

    static Hit productHitOf(ProductRow product) {
        var stock = product.stock() == null ? 0 : product.stock();
        return new Hit("p" + product.id(), SaleItemKind.PRODUCT, product.id(), product.name(), product.sku(), product
                .categoryName(), null, product.price(), stock, Boolean.TRUE.equals(product.active()) && stock > 0);
    }

    static Hit serviceHitOf(ServiceRow service, AnimalSize size) {
        return new Hit("s" + service.id(), SaleItemKind.SERVICE, service.id(), service.name(), "", "", service
                .minutes(), priceOf(service, size), null, true);
    }

    /** The counter services, one of each category first, at {@code size}'s price. */
    static List<Shortcut> shortcutsOf(List<ServiceRow> services, AnimalSize size) {
        var counter = services.stream()
                .filter(PosPresenter::atTheCounter)
                .toList();
        var seen = new LinkedHashSet<ServiceCategory>();
        var firsts = new ArrayList<ServiceRow>();
        for (var service : counter) {
            if (seen.add(service.category())) {
                firsts.add(service);
            }
        }
        var ordered = new ArrayList<>(firsts);
        counter.stream()
                .filter(service -> !firsts.contains(service))
                .forEach(ordered::add);
        return ordered.stream()
                .limit(SHORTCUT_COUNT)
                .map(service -> new Shortcut(service.id(), service.name(), service.category(), service.color(),
                        priceOf(service, size)))
                .toList();
    }

    static boolean atTheCounter(ServiceRow service) {
        return service.category() != NOT_AT_THE_COUNTER && priceOf(service, AnimalSize.M) > 0;
    }

    static int priceOf(ServiceRow service, AnimalSize size) {
        return service.prices()
                .stream()
                .filter(price -> price.size() == size)
                .mapToInt(price -> price.cents())
                .findFirst()
                .orElse(0);
    }

    /** Text with no accents and no case, to compare. */
    static String plain(String text) {
        return Normalizer.normalize(text == null ? "" : text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }

    /** A sale's status, in words. */
    static Message statusOf(SaleStatus status) {
        return switch (status) {
        case PAID -> Messages.salesStatusPaid();
        case CANCELLED -> Messages.salesStatusCancelled();
        default -> Messages.salesStatusDraft();
        };
    }
}

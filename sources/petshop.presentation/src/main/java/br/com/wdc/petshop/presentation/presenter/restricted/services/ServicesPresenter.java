package br.com.wdc.petshop.presentation.presenter.restricted.services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.api.service.ServiceCategoryQuery;
import br.com.wdc.petshop.api.service.ServicePriceUpdate;
import br.com.wdc.petshop.api.service.ServicePriceUpdate.PriceTable;
import br.com.wdc.petshop.api.service.ServiceQuery;
import br.com.wdc.petshop.api.service.ServiceStructs.CategoryRow;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceCategory;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceFields;
import br.com.wdc.petshop.api.service.ServiceStructs.ServicePrices;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceRow;
import br.com.wdc.petshop.api.service.ServiceStructs.SizePrice;
import br.com.wdc.petshop.api.service.ServiceUpdate;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.i18n.TypedNumbers;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.services.ServicesScope.Row;
import br.com.wdc.petshop.presentation.presenter.restricted.services.ServicesScope.Tab;
import br.com.wdc.petshop.presentation.presenter.restricted.services.newservice.ServiceNewKeys;

/**
 * The services' price table: the catalog read once, a tab per category (in the address), the cells edited one by one
 * and kept pending here, across the tabs, until saved at once (the durations service by service, the prices in one
 * table); the adjustment by a percentage of the tab on show, rounded to R$ 0.10. The new service's dialog, over it,
 * tells it of a service registered: the catalog is read again, the pending changes kept.
 */
public class ServicesPresenter extends AbstractCubePresenter<PetshopApplication, ServicesScope> {

    /** The services' categories, in their order. */
    public static final List<ServiceCategory> CATEGORIES = List.of(ServiceCategory.values());

    /** The sizes, from the smallest. */
    public static final List<AnimalSize> SIZES = List.of(AnimalSize.values());

    /** The field of the duration; the others are the sizes. */
    public static final String MINUTES = "minutes";

    /** The shortest and the longest a service takes. */
    public static final int MIN_MINUTES = 5;

    public static final int MAX_MINUTES = 720;

    /** The adjustment's range, in percent. */
    public static final int MIN_ADJUST = -50;

    public static final int MAX_ADJUST = 100;

    /** A change not yet saved: the duration, the prices of some sizes. */
    private record Edit(Integer minutes, Map<AnimalSize, Integer> prices) {

        boolean isEmpty() {
            return this.minutes == null && this.prices.isEmpty();
        }

        int cells() {
            return (this.minutes == null ? 0 : 1) + this.prices.size();
        }
    }

    private record Loaded(List<ServiceRow> services, List<CategoryRow> categories) {
    }

    /** The catalog, once it comes. */
    private List<ServiceRow> services;

    private List<CategoryRow> categories = List.of();

    /** The changes not yet saved, by service, in the order made. */
    private Map<Long, Edit> edits = new LinkedHashMap<>();

    private final Delivery<Loaded> load = this.<Loaded>delivery(this::loaded, this::loadFailed);

    public ServicesPresenter(PetshopApplication app) {
        super(app, new ServicesScope());
        var s = this.scope;
        s.onCategory.bind(this::onCategory);
        s.onEditCell.bind(this::onEditCell);
        s.onAdjust.bind(this::onAdjust);
        s.onSave.bind(this::onSave);
        s.onDiscard.bind(this::onDiscard);
        s.onNew.bind(this::onNew);
        s.onRetry.bind(this::onRetry);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new ServicesKeys(this.app, intent);
        if (!keys.shell()
                .allowEntry(Section.SERVICES, intent)) {
            return false;
        }
        this.scope.category.set(keys.category());
        if (this.services != null) {
            showRows();
        }
        keys.showInParent(this.scope);
        if (!deepest) {
            keys.withOwner(this);
        }
        // back from the dialog: the table at hand holds
        if (initialization) {
            reload();
        }
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new ServicesKeys(this.app, intent).withCategory(this.scope.category.get());
    }

    /** A service was registered: the catalog is read again, the pending changes kept. */
    public void refresh() {
        reload();
    }

    /** The categories, once they came (the new service's dialog offers them). */
    public List<CategoryRow> categories() {
        return this.categories;
    }

    // :: Events

    private void onCategory(ServiceCategory category) {
        if (category != this.scope.category.get()) {
            this.scope.category.set(category);
            showRows();
        }
    }

    private void onEditCell(Long serviceId, String field, String value) {
        var service = serviceOf(serviceId);
        if (service == null || field == null) {
            return;
        }
        var before = this.edits.getOrDefault(service.id(), new Edit(null, Map.of()));
        Edit edit;
        if (MINUTES.equals(field)) {
            edit = minutesEdited(service, before, value);
        } else {
            var size = sizeOf(field);
            edit = size == null ? null : priceEdited(service, before, size, value);
        }
        if (edit == null) {
            return;
        }
        setEdit(service.id(), edit);
        this.scope.notice.set(null);
        showRows();
    }

    /**
     * The edit with the minutes the cell sent, whole, as a program writes them; {@code null} when they are no number
     * or out of range (the notice says so).
     */
    private Edit minutesEdited(ServiceRow service, Edit edit, String value) {
        var minutes = TypedNumbers.whole(value, Integer.MIN_VALUE, Integer.MAX_VALUE);
        if (minutes == null) {
            return null;
        }
        if (minutes < MIN_MINUTES || minutes > MAX_MINUTES) {
            this.scope.notice.set(Messages.servicesMinutesRange());
            return null;
        }
        return new Edit(minutes.equals(service.minutes()) ? null : minutes, edit.prices());
    }

    /** The edit with a size's price the cell sent, in cents; {@code null} when it is no price. */
    private static Edit priceEdited(ServiceRow service, Edit edit, AnimalSize size, String value) {
        var cents = TypedNumbers.plainCents(value);
        if (cents == null || cents < 0 || cents > MAX_CENTS) {
            return null;
        }
        var prices = new LinkedHashMap<>(edit.prices());
        if (cents.equals(priceOf(service, size))) {
            prices.remove(size);
        } else {
            prices.put(size, cents);
        }
        return new Edit(edit.minutes(), Map.copyOf(prices));
    }

    private void onAdjust() {
        var percent = adjustPercent(this.scope.adjust.get(), this.app.language());
        if (percent == null) {
            this.scope.notice.set(Messages.servicesAdjustInvalid());
            return;
        }
        var factor = BigDecimal.ONE.add(percent.movePointLeft(2));
        var shown = visible();
        for (var service : shown) {
            var edit = this.edits.getOrDefault(service.id(), new Edit(null, Map.of()));
            var prices = new LinkedHashMap<AnimalSize, Integer>();
            for (var size : SIZES) {
                var base = edit.prices()
                        .getOrDefault(size, priceOf(service, size));
                // to R$ 0.10, as a counter's price table
                var adjusted = new BigDecimal(base).multiply(factor)
                        .divide(BigDecimal.TEN, 0, RoundingMode.HALF_UP)
                        .intValue() * 10;
                var cents = Math.min(adjusted, MAX_CENTS);
                if (cents != priceOf(service, size)) {
                    prices.put(size, cents);
                }
            }
            setEdit(service.id(), new Edit(edit.minutes(), Map.copyOf(prices)));
        }
        this.scope.notice.set(Messages.servicesAdjusted(percent.stripTrailingZeros()
                .toPlainString(), shown.size()));
        showRows();
    }

    /** Every change, in every tab: the durations service by service, then the prices in one table. */
    private void onSave() {
        if (this.edits.isEmpty()) {
            return;
        }
        var actions = this.app.actions();
        var table = new ArrayList<ServicePrices>();
        try {
            for (var entry : this.edits.entrySet()) {
                var service = serviceOf(entry.getKey());
                if (service == null) {
                    continue;
                }
                var edit = entry.getValue();
                if (edit.minutes() != null) {
                    actions.run(new ServiceUpdate().withServiceId(service.id())
                            .withFields(new ServiceFields(service.category(), service.name(), edit.minutes(), service
                                    .prices(), service.color())));
                }
                if (!edit.prices()
                        .isEmpty()) {
                    table.add(new ServicePrices(service.id(), SIZES.stream()
                            .map(size -> new SizePrice(size, edit.prices()
                                    .getOrDefault(size, priceOf(service, size))))
                            .toList()));
                }
            }
            if (!table.isEmpty()) {
                actions.run(new ServicePriceUpdate().withTable(new PriceTable(List.copyOf(table))));
            }
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            this.scope.notice.set(ApiErrorMessages.of(refused));
            return;
        }
        var count = this.edits.size();
        this.edits = new LinkedHashMap<>();
        this.services = actions.run(new ServiceQuery())
                .services();
        showTabs();
        showRows();
        this.scope.notice.set(Messages.servicesSaved(count));
    }

    private void onDiscard() {
        this.edits = new LinkedHashMap<>();
        this.scope.notice.set(null);
        showRows();
    }

    private void onNew() {
        new ServiceNewKeys(this.app).flip();
    }

    private void onRetry() {
        reload();
    }

    // :: Loading

    private void reload() {
        this.scope.loading.set(true);
        this.load.start(() -> new Loaded(this.app.actions()
                .run(new ServiceQuery())
                .services(),
                this.app.actions()
                        .run(new ServiceCategoryQuery())
                        .categories()));
    }

    private void loaded(Loaded loaded) {
        this.services = loaded.services();
        this.categories = loaded.categories();
        // a service no longer there takes its changes along
        this.edits.keySet()
                .removeIf(id -> serviceOf(id) == null);
        this.scope.loading.set(false);
        this.scope.error.clear();
        showTabs();
        showRows();
    }

    private void loadFailed(Exception caught) {
        this.scope.loading.set(false);
        this.scope.error.set(1, caught instanceof ApiException refused ? ApiErrorMessages.of(refused)
                : Messages.servicesLoadFailed());
    }

    // :: State

    /** The largest price, in cents (R$ 100,000.00). */
    static final int MAX_CENTS = 10_000_000;

    /** The percentage typed, when it is one: {@value #MIN_ADJUST} to {@value #MAX_ADJUST}, not 0. */
    static BigDecimal adjustPercent(String typed, String language) {
        var percent = TypedNumbers.of(typed == null ? null : typed.strip()
                .replaceFirst("%$", ""), language);
        return percent != null && percent.signum() != 0 && percent.compareTo(BigDecimal.valueOf(MIN_ADJUST)) >= 0
                && percent.compareTo(BigDecimal.valueOf(MAX_ADJUST)) <= 0 ? percent : null;
    }

    private ServiceRow serviceOf(Long serviceId) {
        if (this.services == null || serviceId == null) {
            return null;
        }
        return this.services.stream()
                .filter(service -> service.id()
                        .equals(serviceId))
                .findFirst()
                .orElse(null);
    }

    /** The size a grid's column is of; {@code null} for the duration's. */
    private static AnimalSize sizeOf(String field) {
        return SIZES.stream()
                .filter(size -> size.name()
                        .equals(field))
                .findFirst()
                .orElse(null);
    }

    private static int priceOf(ServiceRow service, AnimalSize size) {
        return service.prices()
                .stream()
                .filter(price -> price.size() == size)
                .map(SizePrice::cents)
                .findFirst()
                .orElse(0);
    }

    private List<ServiceRow> visible() {
        var category = this.scope.category.get();
        return this.services == null ? List.of()
                : this.services.stream()
                        .filter(service -> category == null || category.equals(service.category()))
                        .toList();
    }

    private void setEdit(long serviceId, Edit edit) {
        if (edit.isEmpty()) {
            this.edits.remove(serviceId);
        } else {
            this.edits.put(serviceId, edit);
        }
    }

    private void showTabs() {
        var tabs = new ArrayList<Tab>();
        tabs.add(new Tab(null, null, this.services.size()));
        for (var category : this.categories) {
            tabs.add(new Tab(category.id(), category.color(), (int) this.services.stream()
                    .filter(service -> category.id()
                            .equals(service.category()))
                    .count()));
        }
        this.scope.tabs.set(List.copyOf(tabs));
    }

    private void showRows() {
        this.scope.rows.set(visible().stream()
                .map(service -> rowOf(service, this.edits.get(service.id())))
                .toList());
        this.scope.pendingCount.set(this.edits.values()
                .stream()
                .mapToInt(Edit::cells)
                .sum());
        this.scope.pendingServices.set(this.edits.size());
    }

    private static Row rowOf(ServiceRow service, Edit edit) {
        var changed = new ArrayList<String>();
        var minutes = service.minutes();
        if (edit != null && edit.minutes() != null) {
            minutes = edit.minutes();
            changed.add(MINUTES);
        }
        var prices = new ArrayList<Integer>();
        for (var size : SIZES) {
            var cents = edit == null ? null
                    : edit.prices()
                            .get(size);
            if (cents != null) {
                changed.add(size.name());
            }
            prices.add(cents != null ? cents : priceOf(service, size));
        }
        return new Row(service.id(), service.name(), service.category(), service.color(), minutes, List.copyOf(
                prices), List.copyOf(changed));
    }
}

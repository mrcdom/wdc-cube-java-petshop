package br.com.wdc.petshop.presentation.component.productpicker;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import br.com.wdc.framework.commons.function.ThrowingConsumer;
import br.com.wdc.framework.cube.AbstractPresenter;
import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductRow;
import br.com.wdc.petshop.api.catalog.ProductQuery;
import br.com.wdc.petshop.api.catalog.ProductQuery.ProductPage;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.TypedText;
import br.com.wdc.petshop.presentation.component.productpicker.ProductPickerScope.ProductOption;

/**
 * The product picker. The product chosen is its owner's state: the owner is told the user's pick ({@code onChange}),
 * inside the picker's event, decides, and shows it here ({@link #show}). The search is the picker's, on the server,
 * answered off the turn ({@link Delivery}), the last one asked winning; the owner may restrict it ({@link Filter}).
 */
public class ProductPickerPresenter
        extends ChildPresenter<PetshopApplication, AbstractPresenter<PetshopApplication, ?>, ProductPickerScope> {

    /** How many products a search brings. */
    public static final int PAGE_SIZE = 25;

    /** The longest text a search takes. */
    public static final int MAX_TEXT = 80;

    /**
     * What restricts a search, read at each one (the owner may change it).
     *
     * @param supplierId      only this supplier's products; {@code null}: any
     * @param unitId          the unit whose stock the options show; {@code null}: every unit's
     * @param includeInactive the inactive ones too
     */
    public record Filter(Long supplierId, Long unitId, boolean includeInactive) {

        /** Every supplier's active products, every unit's stock. */
        public static final Filter NONE = new Filter(null, null, false);
    }

    /** A search's answer, with the text it was for. */
    private record Found(String text, ProductPage page) {
    }

    private final ThrowingConsumer<Long> onChange;

    private final Supplier<Filter> filter;

    /** The products offered so far, by key. */
    private final Prop<Map<Long, ProductOption>> offered = state("offered", Map.of());

    /** The rows the searches brought, by key: what an owner reads beyond the option (the cost). */
    private final Map<Long, ProductRow> rows = new HashMap<>();

    private final Delivery<Found> search = this.<Found>delivery(this::found, this::searchFailed)
            .complementary();

    public ProductPickerPresenter(AbstractPresenter<PetshopApplication, ?> owner, ThrowingConsumer<Long> onChange) {
        this(owner, onChange, () -> Filter.NONE);
    }

    /**
     * @param onChange told the product picked; the owner decides, and shows it
     * @param filter   what restricts each search
     */
    public ProductPickerPresenter(AbstractPresenter<PetshopApplication, ?> owner, ThrowingConsumer<Long> onChange,
            Supplier<Filter> filter) {
        super(owner, new ProductPickerScope());
        this.onChange = onChange;
        this.filter = filter;
        this.scope.onSearch.bind(this::onSearch);
        this.scope.onPick.bind(this::onPick);
    }

    /** Shows the product chosen; {@code null}: none. */
    public void show(ProductOption selected) {
        this.scope.selected.set(selected);
        if (selected != null && selected.id != null) {
            offer(List.of(selected));
        }
    }

    /** A product a search found (its price, its stock); {@code null} when none did. */
    public ProductOption optionOf(Long productId) {
        return productId == null ? null : this.offered.get()
                .get(productId);
    }

    /** The row a search brought for the product; {@code null} when none did. */
    public ProductRow rowOf(Long productId) {
        return productId == null ? null : this.rows.get(productId);
    }

    /** Turns the field on or off. */
    public void setEnabled(boolean enabled) {
        this.scope.enabled.set(enabled);
    }

    /** {@code options} can be picked from now on, beside those offered before. */
    private void offer(List<ProductOption> options) {
        var all = new HashMap<>(this.offered.get());
        options.forEach(option -> all.put(option.id, option));
        this.offered.set(all);
    }

    private void onSearch(String typed) {
        var text = TypedText.cut(typed == null ? "" : typed.trim(), MAX_TEXT);
        var restrict = this.filter.get();
        var asked = text;
        this.scope.loading.set(true);
        this.search.start(() -> new Found(asked, this.app.actions()
                .run(new ProductQuery()
                        .withSearch(asked.isEmpty() ? null : asked)
                        .withActive(restrict.includeInactive() ? null : Boolean.TRUE)
                        .withSupplierId(restrict.supplierId())
                        .withUnitId(restrict.unitId())
                        .withSize(PAGE_SIZE))
                .page()));
    }

    private void found(Found found) {
        var options = found.page()
                .items()
                .stream()
                .map(row -> new ProductOption(row.id(), row.sku(), row.name(), row.price(), row.stock()))
                .toList();
        offer(options);
        found.page()
                .items()
                .forEach(row -> this.rows.put(row.id(), row));
        this.scope.options.set(options);
        this.scope.total.set(found.page()
                .totalItems());
        this.scope.searched.set(found.text());
        this.scope.loading.set(false);
    }

    private void searchFailed(Exception caught) {
        this.scope.loading.set(false);
        // unexpected: alerted as an action's failure is
        onActionFailure(caught);
    }

    private void onPick(Long productId) throws Exception {
        if (productId == null || !this.offered.get()
                .containsKey(productId)
                || !Boolean.TRUE.equals(this.scope.enabled.get())) {
            return;
        }
        this.onChange.acceptThrows(productId);
    }
}

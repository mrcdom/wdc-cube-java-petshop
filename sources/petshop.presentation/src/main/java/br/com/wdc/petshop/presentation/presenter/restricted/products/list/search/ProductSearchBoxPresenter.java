package br.com.wdc.petshop.presentation.presenter.restricted.products.list.search;

import java.util.List;

import br.com.wdc.framework.cube.AbstractPresenter;
import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.petshop.api.catalog.CatalogStructs.StockFilter;
import br.com.wdc.petshop.api.catalog.ProductSuggest;
import br.com.wdc.petshop.api.catalog.ProductSuggest.SuggestionKind;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.products.ProductsKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.search.ProductSearchBoxScope.Suggestion;

/**
 * The products' search box, a child of the list: the words applied (each in the name, SKU, EAN or category), or a
 * suggestion chosen, applied as the exact name or SKU it names (the list then holds its count). The suggestions are
 * asked over the list's other filters, the newest winning; a failure only closes them. What the box applies is the
 * list's state: it hands it to the owner, one search at a time.
 */
public class ProductSearchBoxPresenter
        extends ChildPresenter<PetshopApplication, AbstractPresenter<PetshopApplication, ?>, ProductSearchBoxScope> {

    /** The fewest letters the box asks suggestions for. */
    public static final int MIN_LENGTH = 2;

    /** What the owner is told the box applies: the words, or the exact name or SKU, the others off. */
    @FunctionalInterface
    public interface OnApply {
        void apply(String search, String name, String sku) throws Exception;
    }

    /** The list's filters the suggestions are asked over. */
    public record Filters(Long unitId, Long categoryId, List<String> tags, Integer priceMin, Integer priceMax,
            StockFilter stock) {
    }

    private final OnApply onApply;

    private final java.util.function.Supplier<Filters> filters;

    private final Delivery<List<Suggestion>> suggest = this.<List<Suggestion>>delivery(this::suggested,
            this::suggestFailed)
            .complementary();

    public ProductSearchBoxPresenter(AbstractPresenter<PetshopApplication, ?> owner, OnApply onApply,
            java.util.function.Supplier<Filters> filters) {
        super(owner, new ProductSearchBoxScope());
        this.onApply = onApply;
        this.filters = filters;
        var s = this.scope;
        s.onSuggest.bind(this::onSuggest);
        s.onSearch.bind(this::onSearch);
        s.onPick.bind(this::onPick);
        s.onDismiss.bind(this::onDismiss);
    }

    /** The search in force (from the address). */
    public void show(String search) {
        this.scope.search.set(search == null ? "" : search);
    }

    private void onSuggest(String typed) {
        var text = ProductsKeys.textOf(typed, ProductsKeys.MAX_SEARCH);
        if (text == null || text.length() < MIN_LENGTH) {
            close();
            return;
        }
        var asked = this.filters.get();
        this.suggest.start(() -> this.app.actions()
                .run(new ProductSuggest().withSearch(text)
                        .withUnitId(asked.unitId())
                        .withCategoryId(asked.categoryId())
                        .withTags(asked.tags())
                        .withPriceMin(asked.priceMin())
                        .withPriceMax(asked.priceMax())
                        .withStock(asked.stock()))
                .suggestions()
                .stream()
                .map(each -> new Suggestion(each.kind() + ":" + each.value(), each.kind(), each.value(), each
                        .count()))
                .toList());
    }

    /** Enter, the button: the words typed (none: no search). */
    private void onSearch(String typed) throws Exception {
        close();
        this.onApply.apply(ProductsKeys.textOf(typed, ProductsKeys.MAX_SEARCH), null, null);
    }

    private void onPick(String id) throws Exception {
        var chosen = this.scope.suggestions.get()
                .stream()
                .filter(each -> each.id.equals(id))
                .findFirst()
                .orElse(null);
        close();
        if (chosen == null) {
            return;
        }
        var value = ProductsKeys.textOf(chosen.value, ProductsKeys.MAX_EXACT);
        this.scope.search.set(value);
        if (chosen.kind == SuggestionKind.SKU) {
            this.onApply.apply(null, null, value);
        } else {
            this.onApply.apply(null, value, null);
        }
    }

    private void onDismiss() {
        close();
    }

    /** No suggestion shown, none on its way. */
    private void close() {
        this.suggest.cancel();
        this.scope.suggestions.set(List.of());
    }

    private void suggested(List<Suggestion> suggestions) {
        this.scope.suggestions.set(suggestions);
    }

    private void suggestFailed(Exception caught) {
        // the box works without them
        this.scope.suggestions.set(List.of());
    }
}

package br.com.wdc.petshop.presentation.presenter.restricted.products.list.search;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.catalog.ProductSuggest.SuggestionKind;

/**
 * The products' search box ({@link ProductSearchBoxPresenter}): the search applied (from the address) and the
 * suggestions for what is being typed. The view keeps the text while the user types and asks for the suggestions once
 * the typing rests; which suggestion is highlighted is the view's.
 */
public class ProductSearchBoxScope extends Scope {

    public static final String CLASS_ID = "041c57a69eab";

    /** The search in force, as the box shows it: the words, or the name or SKU chosen; empty: none. */
    public final Prop<String> search = prop("search", "");

    /** The suggestions for the text typed; empty: none shown. */
    public final Prop<List<Suggestion>> suggestions = prop("suggestions", List.of());

    /** The suggestions for a text (the typing rested). */
    public final EventOf<String> onSuggest = eventOf(1, FormParam.asString("p.text"));

    /** Applies the words typed (Enter, the button). */
    public final EventOf<String> onSearch = eventOf(2, FormParam.asString("p.text"));

    /** Applies a suggestion: the list by its exact name or SKU. */
    public final EventOf<String> onPick = eventOf(3, FormParam.asString("p.id"));

    /** Closes the suggestions (Escape, leaving the box). */
    public final Event onDismiss = event(4);

    /** A suggestion of the box */
    public static final class Suggestion {

        /** Unique in the list: NAME:value or SKU:value */
        public String id;

        /** NAME or SKU */
        public SuggestionKind kind;

        /** The exact name or SKU the list is filtered by, when chosen */
        public String value;

        /** The products it lists */
        public Integer count;

        public Suggestion() {
        }

        public Suggestion(String id, SuggestionKind kind, String value, Integer count) {
            this.id = id;
            this.kind = kind;
            this.value = value;
            this.count = count;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Suggestion that && Objects.equals(this.id, that.id)
                    && Objects.equals(this.kind, that.kind) && Objects.equals(this.value, that.value)
                    && Objects.equals(this.count, that.count);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.kind, this.value, this.count);
        }
    }
}

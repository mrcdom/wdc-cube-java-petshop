package br.com.wdc.petshop.presentation.component.productpicker;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;

/**
 * What the product picker draws ({@link ProductPickerPresenter}): a search field with the products it found, and the
 * one chosen under it. The view words an option ({@code components.productPicker.option}: SKU, name, price, stock).
 */
public class ProductPickerScope extends Scope {

    public static final String CLASS_ID = "e90a6c25b7f4";

    /** The field's label. */
    public final Prop<Message> caption = prop("caption", Messages.componentsProductPickerCaption());

    /** The text {@link #options} were found for. */
    public final Prop<String> searched = prop("searched", "");

    /** The products found for {@link #searched}. */
    public final Prop<List<ProductOption>> options = prop("options", List.of());

    /** How many products the last search matched (more than it brought, at times). */
    public final Prop<Integer> total = prop("total", 0);

    /** A search is on its way. */
    public final Prop<Boolean> loading = prop("loading", false);

    /** The product chosen; {@code null}: none. */
    public final Prop<ProductOption> selected = prop("selected");

    /** The field takes a search. */
    public final Prop<Boolean> enabled = prop("enabled", true);

    /** Searches the products for what was typed. */
    public final EventOf<String> onSearch = eventOf(1, FormParam.asString("p.text"));

    /** Chooses a product found. */
    public final EventOf<Long> onPick = eventOf(2, FormParam.asLong("p.productId"));

    /** A product as the picker offers it. */
    public static final class ProductOption {

        public Long id;

        public String sku;

        /** In the user's language. */
        public String name;

        /** In cents. */
        public Integer price;

        /** Of the owner's unit, or of every unit. */
        public Integer stock;

        public ProductOption() {
        }

        public ProductOption(Long id, String sku, String name, Integer price, Integer stock) {
            this.id = id;
            this.sku = sku;
            this.name = name;
            this.price = price;
            this.stock = stock;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof ProductOption that && Objects.equals(this.id, that.id) && Objects.equals(this.sku,
                    that.sku) && Objects.equals(this.name, that.name) && Objects.equals(this.price, that.price)
                    && Objects.equals(this.stock, that.stock);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.sku, this.name, this.price, this.stock);
        }
    }
}

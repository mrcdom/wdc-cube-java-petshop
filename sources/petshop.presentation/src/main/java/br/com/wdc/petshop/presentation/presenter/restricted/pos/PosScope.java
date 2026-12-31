package br.com.wdc.petshop.presentation.presenter.restricted.pos;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.EventOf3;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleItemKind;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceCategory;
import br.com.wdc.petshop.i18n.Message;

/**
 * The point of sale ({@link PosPresenter}): the cart (a draft on the server), the search of products and counter
 * services, the services' shortcuts at the size chosen, and the customer (a component). The view words and formats what
 * it draws.
 */
public class PosScope extends Scope {

    public static final String CLASS_ID = "01f063d69ff1";

    /** The draft; {@code null}: an empty cart, nothing on the server. */
    public final Prop<Long> sale = prop("sale");

    /** The cart is on its way. */
    public final Prop<Boolean> loading = prop("loading", false);

    /** Why the cart did not come; the view offers to try again. */
    public final ErrorProp<Message> error = errorProp("error");

    /** A word to the cashier: a sale already closed, a change refused. */
    public final Prop<Message> notice = prop("notice");

    /** A change of the cart is on its way. */
    public final Prop<Boolean> busy = prop("busy", false);

    /** The customer picker (a component). */
    public final Prop<Scope> customerPicker = prop("customerPicker");

    /** The customer's name; empty for none. */
    public final Prop<String> customerName = prop("customerName", "");

    /** The text the results answer; empty for none. */
    public final Prop<String> searched = prop("searched", "");

    public final Prop<Boolean> searching = prop("searching", false);

    /** What the search found: products (the exact barcode first), then counter services. */
    public final Prop<List<Hit>> results = prop("results", List.of());

    /** The size the services are priced at: S, M, L or XL. */
    public final Prop<AnimalSize> size = prop("size", AnimalSize.M);

    /** The counter services' shortcuts, at the size's price. */
    public final Prop<List<Shortcut>> shortcuts = prop("shortcuts", List.of());

    /** The cart's items, in their order. */
    public final Prop<List<Line>> lines = prop("lines", List.of());

    /** The draft's total, as the server has it, in cents. */
    public final Prop<Integer> total = prop("total", 0);

    /** The cart goes to the payment. */
    public final Prop<Boolean> canCheckout = prop("canCheckout", false);

    /** Searches for what the user typed (the view waits for the typing to stop). */
    public final EventOf<String> onSearch = eventOf(1, FormParam.asString("p.text"));

    /** Adds what the search found, by its key ({@code p12}, {@code s3}). */
    public final EventOf<String> onAddHit = eventOf(2, FormParam.asString("p.key"));

    /** Enter in the search: the first available of what the text finds (searched now, when it is not what shows). */
    public final EventOf<String> onAddFirst = eventOf(3, FormParam.asString("p.text"));

    /** Adds a shortcut's service, by its id. */
    public final EventOf<Long> onAddShortcut = eventOf(4, FormParam.asLong("p.serviceId"));

    /** Prices the services at a size. */
    public final EventOf<AnimalSize> onSize = eventOf(5, FormParam.asEnum("p.size", AnimalSize.class));

    /** An item edited: its key, its quantity and its discount in cents. */
    public final EventOf3<String, Integer, Integer> onEditLine = eventOf3(6, FormParam.asString("p.key"), FormParam
            .asInt("p.quantity"), FormParam.asInt("p.discount"));

    public final EventOf<String> onRemoveLine = eventOf(7, FormParam.asString("p.key"));

    /** Discards the sale, once the user confirms. */
    public final Event onDiscard = event(8);

    /** Goes to the payment. */
    public final Event onCheckout = event(9);

    public final Event onRetry = event(10);

    /** Something the search found. */
    public static final class Hit {

        /** {@code p<id>} or {@code s<id>}. */
        public String key;

        /** PRODUCT or SERVICE. */
        public SaleItemKind kind;

        public Long refId;

        public String name;

        /** A product's SKU and category; empty for a service. */
        public String sku;

        public String category;

        /** A service's minutes; {@code null} for a product. */
        public Integer minutes;

        /** In cents: a service's at the size chosen. */
        public Integer price;

        /** A product's stock at the unit; {@code null} for a service. */
        public Integer stock;

        /** It may go into the cart: a product in stock, any service. */
        public Boolean available;

        public Hit() {
        }

        public Hit(String key, SaleItemKind kind, Long refId, String name, String sku, String category, Integer minutes,
                Integer price, Integer stock, Boolean available) {
            this.key = key;
            this.kind = kind;
            this.refId = refId;
            this.name = name;
            this.sku = sku;
            this.category = category;
            this.minutes = minutes;
            this.price = price;
            this.stock = stock;
            this.available = available;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Hit that && Objects.equals(this.key, that.key) && Objects.equals(this.kind,
                    that.kind) && Objects.equals(this.refId, that.refId) && Objects.equals(this.name, that.name)
                    && Objects.equals(this.sku, that.sku) && Objects.equals(this.category, that.category) && Objects
                            .equals(this.minutes, that.minutes)
                    && Objects.equals(this.price, that.price) && Objects
                            .equals(this.stock, that.stock)
                    && Objects.equals(this.available,
                            that.available);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.key, this.kind, this.refId, this.name, this.sku, this.category, this.minutes,
                    this.price, this.stock, this.available);
        }
    }

    /** A counter service's shortcut. */
    public static final class Shortcut {

        public Long refId;

        public String name;

        /** Its category, as the schedule names it. */
        public ServiceCategory category;

        /** Its color on the schedule, {@code #rrggbb}. */
        public String color;

        /** At the size chosen, in cents. */
        public Integer price;

        public Shortcut() {
        }

        public Shortcut(Long refId, String name, ServiceCategory category, String color, Integer price) {
            this.refId = refId;
            this.name = name;
            this.category = category;
            this.color = color;
            this.price = price;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Shortcut that && Objects.equals(this.refId, that.refId) && Objects.equals(
                    this.name, that.name) && Objects.equals(this.category, that.category)
                    && Objects.equals(
                            this.color, that.color)
                    && Objects.equals(this.price, that.price);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.refId, this.name, this.category, this.color, this.price);
        }
    }

    /** An item of the cart. */
    public static final class Line {

        /** Its position in the sale. */
        public String key;

        /** PRODUCT or SERVICE. */
        public SaleItemKind kind;

        public Long refId;

        public String name;

        public Integer quantity;

        /** The unit price, in cents. */
        public Integer price;

        /** In cents. */
        public Integer discount;

        /** In cents. */
        public Integer subtotal;

        public Line() {
        }

        public Line(String key, SaleItemKind kind, Long refId, String name, Integer quantity, Integer price,
                Integer discount, Integer subtotal) {
            this.key = key;
            this.kind = kind;
            this.refId = refId;
            this.name = name;
            this.quantity = quantity;
            this.price = price;
            this.discount = discount;
            this.subtotal = subtotal;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Line that && Objects.equals(this.key, that.key) && Objects.equals(this.kind,
                    that.kind) && Objects.equals(this.refId, that.refId) && Objects.equals(this.name, that.name)
                    && Objects.equals(this.quantity, that.quantity) && Objects.equals(this.price, that.price)
                    && Objects.equals(this.discount, that.discount) && Objects.equals(this.subtotal, that.subtotal);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.key, this.kind, this.refId, this.name, this.quantity, this.price, this.discount,
                    this.subtotal);
        }
    }
}

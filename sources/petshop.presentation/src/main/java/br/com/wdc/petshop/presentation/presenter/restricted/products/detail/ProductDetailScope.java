package br.com.wdc.petshop.presentation.presenter.restricted.products.detail;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.catalog.CatalogStructs.StockStatus;
import br.com.wdc.petshop.i18n.Message;

/**
 * A product's record ({@link ProductDetailPresenter}): its heading (SKU, name, category's path, stock), the tabs (the
 * data and the stock at each unit), and the form, as typed, with what is wrong with it.
 */
public class ProductDetailScope extends Scope {

    public static final String CLASS_ID = "c10ae6f45285";

    /** The product; {@code null}: a new one. */
    public final Prop<Long> product = prop();

    /** data or stock. */
    public final Prop<String> tab = prop("data");

    public final Prop<List<String>> tabs = prop(ProductDetailKeys.TABS);

    public final Prop<Boolean> loading = prop(false);

    /** Why the product could not come; the view offers to go back. */
    public final ErrorProp<Message> error = errorProp();

    /** How the last save or deletion went (kept: a failed navigation does not take it back). */
    public final Prop<Message> notice = keptProp(null);

    /** The user changes the catalog (a manager). */
    public final Prop<Boolean> canWrite = prop(false);

    public final Prop<String> sku = prop("");

    /** The name as saved. */
    public final Prop<String> title = prop("");

    public final Prop<List<String>> categoryPath = prop(List.of());

    /** Its stock at every unit, and its status. */
    public final Prop<Integer> stockTotal = prop(0);

    public final Prop<StockStatus> stockStatus = prop(StockStatus.OK);

    public final Prop<String> name = prop("");

    public final Prop<String> ean = prop("");

    /** The price and the cost, in reais, as typed. */
    public final Prop<String> price = prop("");

    public final Prop<String> cost = prop("");

    /** The tags, comma-separated, as typed. */
    public final Prop<String> tags = prop("");

    public final Prop<Boolean> active = prop(true);

    public final Prop<Long> categoryId = prop();

    public final Prop<Long> supplierId = prop();

    /** The margin over the price, in hundredths of a percent; {@code null}: no price or cost typed. */
    public final Prop<Integer> margin = prop();

    /** Something changed since it came. */
    public final Prop<Boolean> dirty = prop(false);

    /** A save was tried: the missing fields show. */
    public final Prop<Boolean> submitted = prop(false);

    public final Prop<Message> nameError = prop();

    public final Prop<Message> eanError = prop();

    public final Prop<Message> priceError = prop();

    public final Prop<Message> costError = prop();

    public final Prop<Message> categoryError = prop();

    public final Prop<Message> supplierError = prop();

    /** The leaf categories, by their path. */
    public final Prop<List<Choice>> categoryOptions = prop(List.of());

    /** The suppliers, by name. */
    public final Prop<List<Choice>> supplierOptions = prop(List.of());

    /** The stock at each unit, by the unit's name. */
    public final Prop<List<Level>> levels = prop(List.of());

    public final EventOf<String> onSyncName = silentEventOf(1, FormParam.asString("p.name"));

    public final EventOf<String> onSyncEan = silentEventOf(2, FormParam.asString("p.ean"));

    public final EventOf<String> onSyncPrice = silentEventOf(3, FormParam.asString("p.price"));

    public final EventOf<String> onSyncCost = silentEventOf(4, FormParam.asString("p.cost"));

    public final EventOf<String> onSyncTags = silentEventOf(5, FormParam.asString("p.tags"));

    /** 1: active; 0: not. */
    public final EventOf<Integer> onActive = eventOf(6, FormParam.asInt("p.active"));

    public final EventOf<Long> onCategory = eventOf(7, FormParam.asLong("p.categoryId"));

    public final EventOf<Long> onSupplier = eventOf(8, FormParam.asLong("p.supplierId"));

    public final EventOf<String> onTab = eventOf(9, FormParam.asString("p.tab"));

    public final Event onSave = event(10);

    public final Event onDiscard = event(11);

    /** Deletes it, once confirmed; one with sales is only deactivated. */
    public final Event onDelete = event(12);

    /** Back to the list, as it was. */
    public final Event onBack = event(13);

    /** Moves its stock, in the stock's dialog. */
    public final Event onMoveStock = event(14);

    /** A category or a supplier to choose */
    public static final class Choice {

        public Long id;

        /** A category's path, or a supplier's name */
        public String label;

        public Choice() {
        }

        public Choice(Long id, String label) {
            this.id = id;
            this.label = label;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Choice that && Objects.equals(this.id, that.id) && Objects.equals(this.label, that.label);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.label);
        }
    }

    /** The product's stock at a unit */
    public static final class Level {

        public Long unitId;

        public String unitName;

        public Integer quantity;

        public Integer minimum;

        /** OK, LOW or OUT_OF_STOCK */
        public StockStatus status;

        /** Empty for none */
        public String batch;

        /** YYYY-MM-DD; {@code null} for never */
        public String expires;

        public Level() {
        }

        public Level(Long unitId, String unitName, Integer quantity, Integer minimum, StockStatus status, String batch, String expires) {
            this.unitId = unitId;
            this.unitName = unitName;
            this.quantity = quantity;
            this.minimum = minimum;
            this.status = status;
            this.batch = batch;
            this.expires = expires;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Level that && Objects.equals(this.unitId, that.unitId) && Objects.equals(this.unitName, that.unitName) && Objects.equals(this.quantity, that.quantity) && Objects.equals(this.minimum, that.minimum) && Objects.equals(this.status, that.status) && Objects.equals(this.batch, that.batch) && Objects.equals(this.expires, that.expires);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.unitId, this.unitName, this.quantity, this.minimum, this.status, this.batch, this.expires);
        }
    }
}

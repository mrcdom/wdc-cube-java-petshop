package br.com.wdc.petshop.presentation.presenter.restricted.products.detail;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FieldProp;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.MarkedField;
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
    public final Prop<Long> product = prop("product");

    /** The tab on show. */
    public final Prop<ProductDetailTab> tab = prop("tab", ProductDetailTab.DATA);

    public final Prop<Boolean> loading = prop("loading", false);

    /** Why the product could not come; the view offers to go back. */
    public final ErrorProp<Message> error = errorProp("error");

    /** How the last save or deletion went (kept: a failed navigation does not take it back). */
    public final Prop<Message> notice = keptProp("notice", null);

    /** The user changes the catalog (a manager). */
    public final Prop<Boolean> canWrite = prop("canWrite", false);

    public final Prop<String> sku = prop("sku", "");

    /** The name as saved. */
    public final Prop<String> title = prop("title", "");

    public final Prop<List<String>> categoryPath = prop("categoryPath", List.of());

    /** Its stock at every unit, and its status. */
    public final Prop<Integer> stockTotal = prop("stockTotal", 0);

    public final Prop<StockStatus> stockStatus = prop("stockStatus", StockStatus.OK);

    public final MarkedField<String, Message> name = markedLiveField(1, FormParam.asString("name"), "");

    public final MarkedField<String, Message> ean = markedLiveField(2, FormParam.asString("ean"), "");

    /** The price and the cost, in reais, as typed. */
    public final MarkedField<String, Message> price = markedLiveField(3, FormParam.asString("price"), "");

    public final MarkedField<String, Message> cost = markedLiveField(4, FormParam.asString("cost"), "");

    /** The tags, comma-separated, as typed. */
    public final FieldProp<String> tags = liveField(5, FormParam.asString("tags"), "");

    public final Prop<Boolean> active = prop("active", true);

    public final Prop<Long> categoryId = prop("categoryId");

    public final Prop<Long> supplierId = prop("supplierId");

    /** The margin over the price, in hundredths of a percent; {@code null}: no price or cost typed. */
    public final Prop<Integer> margin = prop("margin");

    /** Something changed since it came. */
    public final Prop<Boolean> dirty = prop("dirty", false);

    /**
     * What is wrong with the category and the supplier, which are chosen, not typed (a field's mark goes beside it).
     */
    public final Prop<Message> categoryError = prop("categoryError");

    public final Prop<Message> supplierError = prop("supplierError");

    /** The leaf categories, by their path. */
    public final Prop<List<Choice>> categoryOptions = prop("categoryOptions", List.of());

    /** The suppliers, by name. */
    public final Prop<List<Choice>> supplierOptions = prop("supplierOptions", List.of());

    /** The stock at each unit, by the unit's name. */
    public final Prop<List<Level>> levels = prop("levels", List.of());

    /** 1: active; 0: not. */
    public final EventOf<Integer> onActive = eventOf(6, FormParam.asInt("p.active"));

    public final EventOf<Long> onCategory = eventOf(7, FormParam.asLong("p.categoryId"));

    public final EventOf<Long> onSupplier = eventOf(8, FormParam.asLong("p.supplierId"));

    public final EventOf<ProductDetailTab> onTab = eventOf(9, FormParam.asEnum("p.tab", ProductDetailTab.class));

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
            return other instanceof Choice that && Objects.equals(this.id, that.id)
                    && Objects.equals(this.label, that.label);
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

        public Level(Long unitId, String unitName, Integer quantity, Integer minimum, StockStatus status, String batch,
                String expires) {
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
            return other instanceof Level that && Objects.equals(this.unitId, that.unitId)
                    && Objects.equals(this.unitName, that.unitName) && Objects.equals(this.quantity, that.quantity)
                    && Objects.equals(this.minimum, that.minimum) && Objects.equals(this.status, that.status)
                    && Objects.equals(this.batch, that.batch) && Objects.equals(this.expires, that.expires);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.unitId, this.unitName, this.quantity, this.minimum, this.status, this.batch,
                    this.expires);
        }
    }
}

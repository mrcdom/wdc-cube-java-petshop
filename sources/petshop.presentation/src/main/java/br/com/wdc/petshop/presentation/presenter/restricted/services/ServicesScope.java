package br.com.wdc.petshop.presentation.presenter.restricted.services;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.EventOf3;
import br.com.wdc.framework.cube.FieldProp;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceCategory;
import br.com.wdc.petshop.i18n.Message;

/**
 * The price table of the services ({@link ServicesPresenter}): a tab per category (in the address), the services'
 * durations and prices for each size, edited cell by cell, the changes pending until saved, and the percentage
 * adjustment of the tab on show. The view words the categories and formats the money and the durations.
 */
public class ServicesScope extends Scope {

    public static final String CLASS_ID = "de9d7b481331";

    /** The tabs: every category first, then each one, in their order. */
    public final Prop<List<Tab>> tabs = prop("tabs", List.of());

    /** The tab on show; {@code null}: every category. */
    public final Prop<ServiceCategory> category = prop("category");

    /** The sizes of the prices' columns, from the smallest. */
    public final Prop<List<AnimalSize>> sizes = prop("sizes", ServicesPresenter.SIZES);

    /** The tab's services, by category and name. */
    public final Prop<List<Row>> rows = prop("rows", List.of());

    /** The cells changed and not saved, in every tab. */
    public final Prop<Integer> pendingCount = prop("pendingCount", 0);

    /** The services with a change not saved, in every tab. */
    public final Prop<Integer> pendingServices = prop("pendingServices", 0);

    /** The percentage of the adjustment, as typed. */
    public final FieldProp<String> adjust = field(FormParam.asString("adjust"), "5");

    /** How the last edit, adjustment or save went (kept: a failed navigation does not take it back). */
    public final Prop<Message> notice = keptProp("notice", null);

    public final Prop<Boolean> loading = prop("loading", false);

    /** Why the table did not come; the view offers to try again. */
    public final ErrorProp<Message> error = errorProp("error");

    /** Shows a category's tab; empty for every one. */
    public final EventOf<ServiceCategory> onCategory = eventOf(1,
            FormParam.asEnum("p.category", ServiceCategory.class));

    /** A cell edited: the service, the field ({@code minutes} or a size) and the value typed (minutes, or reais). */
    public final EventOf3<Long, String, String> onEditCell = eventOf3(2, FormParam.asLong("p.serviceId"),
            FormParam.asString("p.field"), FormParam.asString("p.value"));

    /** Adjusts the prices of the tab on show by the percentage (pending until saved). */
    public final Event onAdjust = event(4);

    /** Saves every change, in every tab. */
    public final Event onSave = event(5);

    public final Event onDiscard = event(6);

    /** Registers a service, in a dialog. */
    public final Event onNew = event(7);

    public final Event onRetry = event(8);

    /** A tab of the price table: a category, or every one */
    public static final class Tab {

        /** The category's code; {@code null}: every one */
        public ServiceCategory category;

        /** Its color, #rrggbb; {@code null} for every one */
        public String color;

        /** Its services */
        public Integer count;

        public Tab() {
        }

        public Tab(ServiceCategory category, String color, Integer count) {
            this.category = category;
            this.color = color;
            this.count = count;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Tab that && Objects.equals(this.category, that.category)
                    && Objects.equals(this.color, that.color) && Objects.equals(this.count, that.count);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.category, this.color, this.count);
        }
    }

    /** A service of the price table, with the changes not yet saved over it */
    public static final class Row {

        public Long id;

        /** In the user's language */
        public String name;

        public ServiceCategory category;

        /** #rrggbb */
        public String color;

        public Integer minutes;

        /** Its price for each size, from the smallest ({@link ServicesPresenter#SIZES}), in cents */
        public List<Integer> prices;

        /** The fields with a change not yet saved: {@code minutes} and the sizes */
        public List<String> changed;

        public Row() {
        }

        public Row(Long id, String name, ServiceCategory category, String color, Integer minutes, List<Integer> prices,
                List<String> changed) {
            this.id = id;
            this.name = name;
            this.category = category;
            this.color = color;
            this.minutes = minutes;
            this.prices = prices;
            this.changed = changed;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Row that && Objects.equals(this.id, that.id) && Objects.equals(this.name, that.name)
                    && Objects.equals(this.category, that.category) && Objects.equals(this.color, that.color)
                    && Objects.equals(this.minutes, that.minutes) && Objects.equals(this.prices, that.prices)
                    && Objects.equals(this.changed, that.changed);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name, this.category, this.color, this.minutes, this.prices, this.changed);
        }
    }
}

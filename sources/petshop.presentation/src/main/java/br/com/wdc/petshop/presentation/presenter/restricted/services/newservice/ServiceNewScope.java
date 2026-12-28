package br.com.wdc.petshop.presentation.presenter.restricted.services.newservice;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.EventOf2;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceCategory;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.presentation.presenter.restricted.services.ServicesPresenter;

/**
 * A new service ({@link ServiceNewPresenter}): its name, category, duration and price for each size, as typed, and
 * what is wrong with them. The view words the categories and the sizes.
 */
public class ServiceNewScope extends Scope {

    public static final String CLASS_ID = "6b5b509c226c";

    public final Prop<String> name = prop("");

    /** The category's code; {@code null}: none chosen. */
    public final Prop<ServiceCategory> category = prop();

    /** The duration, in minutes, as typed. */
    public final Prop<String> minutes = prop("60");

    /** The sizes, from the smallest. */
    public final Prop<List<AnimalSize>> sizes = prop(ServicesPresenter.SIZES);

    /** The price for each size, in reais, as typed. */
    public final Prop<List<String>> prices = prop(List.of("", "", "", ""));

    /** The categories, in their order. */
    public final Prop<List<CategoryChoice>> categories = prop(List.of());

    /** A save was tried: the missing fields show. */
    public final Prop<Boolean> submitted = prop(false);

    public final Prop<Message> nameError = prop();

    public final Prop<Message> categoryError = prop();

    public final Prop<Message> minutesError = prop();

    /** The sizes whose price is missing or wrong. */
    public final Prop<List<AnimalSize>> priceErrors = prop(List.of());

    /** Why the save was refused (kept: a failed navigation does not take it back). */
    public final Prop<Message> failure = keptProp(null);

    public final EventOf<String> onSyncName = silentEventOf(1, FormParam.asString("p.name"));

    public final EventOf<ServiceCategory> onCategory = eventOf(2, FormParam.asEnum("p.category", ServiceCategory.class));

    public final EventOf<String> onSyncMinutes = silentEventOf(3, FormParam.asString("p.minutes"));

    /** A size's price typed: the size and the text. */
    public final EventOf2<AnimalSize, String> onSyncPrice = silentEventOf2(4, FormParam.asEnum("p.size", AnimalSize.class), FormParam
            .asString("p.price"));

    public final Event onSave = event(5);

    /** Back to the price table, as it is. */
    public final Event onClose = event(6);

    /** A category to choose */
    public static final class CategoryChoice {

        /** Its code */
        public ServiceCategory id;

        /** #rrggbb */
        public String color;

        public CategoryChoice() {
        }

        public CategoryChoice(ServiceCategory id, String color) {
            this.id = id;
            this.color = color;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof CategoryChoice that && Objects.equals(this.id, that.id) && Objects.equals(this.color, that.color);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.color);
        }
    }
}

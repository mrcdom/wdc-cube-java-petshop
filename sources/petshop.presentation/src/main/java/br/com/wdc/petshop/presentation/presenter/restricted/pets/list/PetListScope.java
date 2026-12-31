package br.com.wdc.petshop.presentation.presenter.restricted.pets.list;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.presentation.presenter.restricted.pets.PetLayout;
import br.com.wdc.petshop.presentation.presenter.restricted.structs.PetCard;

/**
 * The pets' list ({@link PetListPresenter}): the filters, the page and the view (the section's state), the page's pets
 * as cards or as a grid, and each filter's counts under the other filters.
 */
public class PetListScope extends Scope {

    public static final String CLASS_ID = "8b1e5f3a2c96";

    /** The search applied; empty for none. */
    public final Prop<String> search = prop("search", "");

    /** The species filter; {@code null} for every one. */
    public final Prop<String> species = prop("species");

    /** The size filter (S, M, L, XL); {@code null} for every one. */
    public final Prop<AnimalSize> size = prop("size");

    /** The page, from 1. */
    public final Prop<Integer> page = prop("page", 1);

    public final Prop<Integer> pageSize = prop("pageSize", PetListPresenter.PAGE_SIZE);

    /** How it shows them. */
    public final Prop<PetLayout> view = prop("view", PetLayout.CARDS);

    public final Prop<List<PetCard>> pets = prop("pets", List.of());

    /** The pets the filters select. */
    public final Prop<Integer> total = prop("total", 0);

    public final Prop<Boolean> loading = prop("loading", false);

    public final ErrorProp<Message> error = errorProp("error");

    /** The profile registers pets. */
    public final Prop<Boolean> canCreate = prop("canCreate", false);

    /** Each species' pets under the other filters, by name; empty while unknown. */
    public final Prop<List<FacetCount>> speciesCounts = prop("speciesCounts", List.of());

    /** Each size's pets under the other filters, from the smallest; empty while unknown. */
    public final Prop<List<FacetCount>> sizeCounts = prop("sizeCounts", List.of());

    /** Searches for what the user typed (the view waits for the typing to stop, or Enter). */
    public final EventOf<String> onSearch = eventOf(1, FormParam.asString("p.text"));

    /** Filters by a species; empty for every one. */
    public final EventOf<String> onSpecies = eventOf(2, FormParam.asString("p.species"));

    /** Filters by a size; empty for every one. */
    public final EventOf<AnimalSize> onSize = eventOf(3, FormParam.asEnum("p.size", AnimalSize.class));

    /** Goes to a page, from 1. */
    public final EventOf<Integer> onPage = eventOf(4, FormParam.asInt("p.page"));

    /** Shows the page as cards or as a grid. */
    public final EventOf<PetLayout> onView = eventOf(5, FormParam.asEnum("p.view", PetLayout.class));

    public final Event onClearFilters = event(6);

    public final Event onRetry = event(7);

    /** Registers a pet: the customer is chosen in the registration. */
    public final Event onNew = event(8);

    /** Opens a pet's record. */
    public final EventOf<Long> onOpen = eventOf(9, FormParam.asLong("p.petId"));

    /** A filter's value and its pets under the other filters. */
    public static final class FacetCount {

        /** The species' id, or the size. */
        public String code;

        /** The species' name; empty for a size (the view words it). */
        public String name;

        public Integer count;

        public FacetCount() {
        }

        public FacetCount(String code, String name, Integer count) {
            this.code = code;
            this.name = name;
            this.count = count;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof FacetCount that && Objects.equals(this.code, that.code) && Objects.equals(
                    this.name, that.name) && Objects.equals(this.count, that.count);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.code, this.name, this.count);
        }
    }
}

package br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.FieldProp;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.MarkedField;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.api.pet.PetStructs.Sex;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.presentation.presenter.restricted.structs.SpeciesOption;

/**
 * The pet record's Data tab: the registration of a new pet, or the pet's, changed in place. Each field comes back as it
 * is typed (a live form field, framework ADR 0126), which marks the draft changed.
 */
public class PetDataTabScope extends Scope {

    public static final String CLASS_ID = "a2c7e9f41b38";

    /** A new pet's registration. */
    public final Prop<Boolean> isNew = prop("isNew", false);

    /** Shown, with no way to change it (a profile that may not). */
    public final Prop<Boolean> readOnly = prop("readOnly", false);

    public final MarkedField<String, Message> name = markedLiveField(1, FormParam.asString("name"), "");

    /** One of {@link #speciesOptions}. */
    public final FieldProp<String> speciesId = liveField(2, FormParam.asString("speciesId"), null);

    /** The species the pet shop has. */
    public final Prop<List<SpeciesOption>> speciesOptions = prop("speciesOptions", List.of());

    /** The breed, one of {@link #breeds}; {@code null}: mixed breed. */
    public final FieldProp<Long> breedId = liveField(3, FormParam.asLong("breedId"), null);

    /** The species' breeds, by name. */
    public final Prop<List<BreedChoice>> breeds = prop("breeds", List.of());

    public final Prop<Boolean> loadingBreeds = prop("loadingBreeds", false);

    /** S, M, L or XL. */
    public final FieldProp<AnimalSize> size = liveField(4, FormParam.asEnum("size", AnimalSize.class), AnimalSize.M);

    /** M or F. */
    public final FieldProp<Sex> sex = liveField(5, FormParam.asEnum("sex", Sex.class), Sex.M);

    public final FieldProp<String> coat = liveField(6, FormParam.asString("coat"), "");

    /** {@code YYYY-MM-DD}; empty when unknown. */
    public final MarkedField<LocalDate, Message> birth = markedLiveField(7, FormParam.asDate("birth"), null);

    public final FieldProp<Boolean> neutered = liveField(8, FormParam.of("neutered",
            value -> Boolean.TRUE.equals(value) || "true".equals(String.valueOf(value))), false);

    public final FieldProp<String> allergies = liveField(9, FormParam.asString("allergies"), "");

    /** The customer, when fixed (the customer record, or a pet that exists); empty while it is chosen. */
    public final Prop<String> customerName = prop("customerName", "");

    /** Chooses the customer of a new pet, when the mount fixes none (a component). */
    public final Prop<Scope> customerPicker = prop("customerPicker");

    public final Prop<Boolean> saving = prop("saving", false);

    /** Changed since it was shown or saved. */
    public final Prop<Boolean> dirty = prop("dirty", false);

    public final Prop<Message> customerError = prop("customerError");

    /** Why the last save was refused. */
    public final ErrorProp<Message> error = errorProp("error");

    public final Event onSave = event(10);

    /** Gives up: the pet as it was, or, for a new one, back where the record was opened from. */
    public final Event onCancel = event(11);

    /** A breed to choose. */
    public static final class BreedChoice {

        public Long id;

        public String name;

        public BreedChoice() {
        }

        public BreedChoice(Long id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof BreedChoice that && Objects.equals(this.id, that.id) && Objects.equals(this.name,
                    that.name);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name);
        }
    }
}

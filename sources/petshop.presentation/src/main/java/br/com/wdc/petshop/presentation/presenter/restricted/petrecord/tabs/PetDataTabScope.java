package br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.api.pet.PetStructs.Sex;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.presentation.presenter.restricted.structs.SpeciesOption;

/**
 * The pet record's Data tab: the registration of a new pet, or the pet's, changed in place. What the user types comes
 * back as it is typed (silent events).
 */
public class PetDataTabScope extends Scope {

    public static final String CLASS_ID = "a2c7e9f41b38";

    /** A new pet's registration. */
    public final Prop<Boolean> isNew = prop(false);

    /** Shown, with no way to change it (a profile that may not). */
    public final Prop<Boolean> readOnly = prop(false);

    public final Prop<String> name = prop("");

    /** One of {@link #speciesOptions}. */
    public final Prop<String> speciesId = prop();

    /** The species the pet shop has. */
    public final Prop<List<SpeciesOption>> speciesOptions = prop(List.of());

    /** The breed, one of {@link #breeds}; {@code null}: mixed breed. */
    public final Prop<Long> breedId = prop();

    /** The species' breeds, by name. */
    public final Prop<List<BreedChoice>> breeds = prop(List.of());

    public final Prop<Boolean> loadingBreeds = prop(false);

    /** S, M, L or XL. */
    public final Prop<AnimalSize> size = prop(AnimalSize.M);

    /** M or F. */
    public final Prop<Sex> sex = prop(Sex.M);

    public final Prop<String> coat = prop("");

    /** {@code YYYY-MM-DD}; empty when unknown. */
    public final Prop<String> birth = prop("");

    public final Prop<Boolean> neutered = prop(false);

    public final Prop<String> allergies = prop("");

    /** The customer, when fixed (the customer record, or a pet that exists); empty while it is chosen. */
    public final Prop<String> customerName = prop("");

    /** Chooses the customer of a new pet, when the mount fixes none (a component). */
    public final Prop<Scope> customerPicker = prop();

    public final Prop<Boolean> saving = prop(false);

    /** Changed since it was shown or saved. */
    public final Prop<Boolean> dirty = prop(false);

    /** What is wrong with each field; {@code null}: nothing. */
    public final Prop<Message> nameError = prop();

    public final Prop<Message> customerError = prop();

    public final Prop<Message> birthError = prop();

    /** Why the last save was refused. */
    public final ErrorProp<Message> error = errorProp();

    public final EventOf<String> onSyncName = silentEventOf(1, FormParam.asString("p.name"));

    public final EventOf<String> onSyncSpecies = silentEventOf(2, FormParam.asString("p.speciesId"));

    /** The breed by its id; 0 for a mixed breed. */
    public final EventOf<Long> onSyncBreed = silentEventOf(3, FormParam.asLong("p.breedId"));

    public final EventOf<AnimalSize> onSyncSize = silentEventOf(4, FormParam.asEnum("p.size", AnimalSize.class));

    public final EventOf<Sex> onSyncSex = silentEventOf(5, FormParam.asEnum("p.sex", Sex.class));

    public final EventOf<String> onSyncCoat = silentEventOf(6, FormParam.asString("p.coat"));

    /** The birth day, {@code YYYY-MM-DD}; empty for none. */
    public final EventOf<String> onSyncBirth = silentEventOf(7, FormParam.asString("p.birth"));

    public final EventOf<Boolean> onSyncNeutered = silentEventOf(8, FormParam.of("p.neutered",
            value -> Boolean.TRUE.equals(value) || "true".equals(String.valueOf(value))));

    public final EventOf<String> onSyncAllergies = silentEventOf(9, FormParam.asString("p.allergies"));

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

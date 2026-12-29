package br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.api.customer.CustomerGet;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.api.pet.BreedQuery;
import br.com.wdc.petshop.api.pet.BreedQuery.BreedRow;
import br.com.wdc.petshop.api.pet.PetCreate;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.api.pet.PetStructs.PetFields;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.api.pet.PetStructs.Sex;
import br.com.wdc.petshop.api.pet.PetUpdate;
import br.com.wdc.petshop.api.pet.SpeciesQuery.SpeciesRow;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.component.customerpicker.CustomerPickerPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordTab;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetDataTabScope.BreedChoice;
import br.com.wdc.petshop.presentation.presenter.restricted.structs.SpeciesOption;

/**
 * The pet record's Data tab: the registration of a new pet (its customer the mount's, or chosen in the picker) or the
 * pet's, changed in place. A change writes every field: the weighings, the photos and the parents as they are.
 */
public class PetDataTabPresenter extends ChildPresenter<PetshopApplication, PetRecordPresenter, PetDataTabScope>
        implements PetRecordTab {

    /** The longest name, coat and allergies. */
    static final int MAX_NAME = 40;

    static final int MAX_COAT = 40;

    static final int MAX_ALLERGIES = 200;

    private final CustomerPickerPresenter picker;

    /** The pet as last shown or saved; {@code null} for a new one. */
    private PetRow pet;

    /** The customer of a new pet. */
    private Long customerId;

    /** The owner tried to save: the empty required fields are marked. */
    private boolean submitted;

    private final Delivery<Breeds> breedsLoad = this.<Breeds>delivery(this::breedsLoaded)
            .complementary();

    private final Delivery<CustomerRow> customerLabel = this.<CustomerRow>delivery(this::customerFound)
            .complementary();

    private record Breeds(String speciesId, List<BreedRow> breeds) {
    }

    public PetDataTabPresenter(PetRecordPresenter owner) {
        super(owner, new PetDataTabScope());
        var s = this.scope;
        this.picker = new CustomerPickerPresenter(this, new CustomerPickerPresenter.Handlers(this::pickCustomer,
                () -> pickCustomer(null), () -> null));
        this.picker.scope.caption.set(Messages.petsDataOwner());
        s.readOnly.set(!PetStructs.WRITERS.contains(owner.profile()));
        s.speciesOptions.set(this.app.species()
                .stream()
                .map(SpeciesOption::of)
                .toList());
        s.name.onInput(this::onName);
        s.speciesId.onInput(this::onSpeciesId);
        s.breedId.onInput(this::onBreedId);
        s.size.onInput(this::onSize);
        s.sex.onInput(this::onSex);
        s.coat.onInput(this::onCoat);
        s.birth.onInput(this::onBirth);
        s.neutered.onInput(this::onNeutered);
        s.allergies.onInput(this::onAllergies);
        s.onSave.bind(this::onSave);
        s.onCancel.bind(this::onCancel);
    }

    @Override
    public void enter(boolean created) {
        if (!created || this.owner.petId() != null) {
            return;
        }
        // a new registration: the customer is the mount's, or chosen here
        var s = this.scope;
        s.isNew.set(true);
        clear();
        var fixed = this.owner.fixedCustomer();
        this.customerId = fixed;
        s.customerPicker.set(fixed == null ? this.picker.scope : null);
        if (fixed != null) {
            this.customerLabel.start(() -> this.app.actions()
                    .run(new CustomerGet().withCustomerId(fixed))
                    .customer());
        }
    }

    /** A pet that comes again does not wipe out what is being changed. */
    @Override
    public void showPet(PetRow pet) {
        if (this.pet != null && Objects.equals(this.pet.id(), pet.id()) && Boolean.TRUE.equals(this.scope.dirty
                .get())) {
            return;
        }
        this.pet = pet;
        var s = this.scope;
        var speciesChanged = !Objects.equals(s.speciesId.get(), pet.speciesId()) || s.breeds.get()
                .isEmpty();
        s.isNew.set(false);
        s.customerPicker.set(null);
        this.customerId = pet.customerId();
        s.customerName.set(pet.customerName());
        s.name.set(pet.name());
        s.speciesId.set(pet.speciesId());
        s.breedId.set(pet.breedId());
        s.size.set(pet.size());
        s.sex.set(pet.sex());
        s.coat.set(pet.coat());
        s.birth.set(pet.birth() == null ? "" : pet.birth());
        s.neutered.set(Boolean.TRUE.equals(pet.neutered()));
        s.allergies.set(pet.allergies());
        s.dirty.set(false);
        s.error.clear();
        this.submitted = false;
        mark();
        if (speciesChanged) {
            loadBreeds();
        }
    }

    // :: What the user types

    private void onName(String typed) {
        typed(this.scope.name, cut(typed, MAX_NAME));
    }

    /** Another species: its breeds, and no breed chosen. */
    private void onSpeciesId(String species) {
        // another species: its breeds, and no breed chosen; one the pet shop does not have, none (the save refuses it)
        this.scope.breedId.set(null);
        this.scope.breeds.set(List.of());
        edited();
        if (species != null && this.app.species(species) != null) {
            loadBreeds();
        }
    }

    /** A breed not of the species is ignored. */
    private void onBreedId(Long breedId) {
        var chosen = breedId == null || breedId <= 0 ? null : breedId;
        // a breed not of the species is none: mixed breed
        if (chosen == null || this.scope.breeds.get()
                .stream()
                .noneMatch(breed -> breed.id.equals(chosen))) {
            this.scope.breedId.set(null);
        }
        edited();
    }

    private void onSize(AnimalSize size) {
        edited();
    }

    private void onSex(Sex sex) {
        edited();
    }

    private void onCoat(String typed) {
        typed(this.scope.coat, cut(typed, MAX_COAT));
    }

    private void onBirth(String typed) {
        this.scope.birth.set(typed == null ? "" : typed.trim());
        edited();
    }

    private void onNeutered(Boolean neutered) {
        this.scope.neutered.set(Boolean.TRUE.equals(neutered));
        edited();
    }

    private void onAllergies(String typed) {
        typed(this.scope.allergies, cut(typed, MAX_ALLERGIES));
    }

    private void pickCustomer(Long id) {
        this.customerId = id;
        this.scope.dirty.set(true);
        mark();
    }

    private void customerFound(CustomerRow row) {
        if (Objects.equals(row.id(), this.customerId)) {
            this.scope.customerName.set(row.name());
        }
    }

    /** The user changed {@code field}, kept as {@code kept}: it goes back only when it had to be cut. */
    private void typed(Prop<String> field, String kept) {
        field.set(kept);
        edited();
    }

    /** The user changed a field: the draft differs from what came (a reaction runs only on a change). */
    private void edited() {
        this.scope.dirty.set(true);
        mark();
    }

    // :: Saving

    private void onSave() {
        var s = this.scope;
        this.submitted = true;
        mark();
        if (Boolean.TRUE.equals(s.readOnly.get()) || !valid()) {
            return;
        }
        s.error.clear();
        try {
            if (this.pet == null) {
                var created = this.app.actions()
                        .run(new PetCreate().withFields(read(List.of(), List.of(), null, null, null)))
                        .pet();
                s.dirty.set(false);
                this.pet = created;
                this.owner.petCreated(created);
            } else {
                var row = this.pet;
                var saved = this.app.actions()
                        .run(new PetUpdate().withPetId(row.id())
                                .withFields(read(row.weights(), row.photos()
                                        .stream()
                                        .map(photo -> photo.id())
                                        .toList(), row.mainPhotoId(), row.fatherId(), row.motherId())))
                        .pet();
                s.dirty.set(false);
                this.pet = saved;
                this.owner.petChanged(saved);
            }
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            s.error.set(1, ApiErrorMessages.of(refused));
        }
    }

    private void onCancel() {
        if (this.pet != null) {
            this.scope.dirty.set(false);
            showPet(this.pet);
        } else {
            this.owner.back();
        }
    }

    private PetFields read(List<PetStructs.Weighing> weights, List<Long> photos, Long mainPhotoId, Long fatherId,
            Long motherId) {
        var s = this.scope;
        return new PetFields(this.customerId, s.name.get()
                .trim(), s.speciesId.get(), s.breedId.get(), s.size.get(), s.sex.get(), s.coat.get()
                        .trim(),
                s.birth.get()
                        .isEmpty() ? null : s.birth.get(),
                s.neutered.get(), s.allergies.get()
                        .trim(),
                weights, photos, mainPhotoId, fatherId, motherId);
    }

    // :: What is wrong

    private boolean valid() {
        var s = this.scope;
        return !s.name.get()
                .isBlank() && this.customerId != null && birthError() == null;
    }

    private void mark() {
        var s = this.scope;
        s.nameError.set(this.submitted && s.name.get()
                .isBlank() ? Messages.petsDataNameRequired() : null);
        s.customerError.set(this.submitted && this.customerId == null ? Messages.petsDataOwnerRequired() : null);
        s.birthError.set(birthError());
    }

    /** A birth in the future, or no day. */
    private Message birthError() {
        var birth = this.scope.birth.get();
        if (birth.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(birth)
                    .isAfter(LocalDate.now(this.app.clock())) ? Messages.petsDataBirthFuture() : null;
        } catch (DateTimeParseException wrong) {
            return Messages.petsDataBirthFuture();
        }
    }

    // :: The breeds

    private void loadBreeds() {
        var species = this.scope.speciesId.get();
        this.scope.loadingBreeds.set(true);
        this.breedsLoad.start(() -> new Breeds(species, this.app.actions()
                .run(new BreedQuery().withSpeciesId(species))
                .breeds()));
    }

    private void breedsLoaded(Breeds loaded) {
        if (!loaded.speciesId()
                .equals(this.scope.speciesId.get())) {
            return;
        }
        this.scope.loadingBreeds.set(false);
        this.scope.breeds.set(loaded.breeds()
                .stream()
                .map(breed -> new BreedChoice(breed.id(), breed.name()))
                .toList());
    }

    private void clear() {
        var s = this.scope;
        s.name.set("");
        s.speciesId.set(usualSpecies());
        s.breedId.set(null);
        s.size.set(AnimalSize.M);
        s.sex.set(Sex.M);
        s.coat.set("");
        s.birth.set("");
        s.neutered.set(false);
        s.allergies.set("");
        s.dirty.set(false);
        this.submitted = false;
        mark();
        loadBreeds();
    }

    private static String cut(String text, int max) {
        var value = text == null ? "" : text;
        return value.length() > max ? value.substring(0, max) : value;
    }

    /** A new pet's species: the one most of the pets are; none without species. */
    private String usualSpecies() {
        return this.app.species()
                .stream()
                .max(Comparator.comparingLong(SpeciesRow::petCount))
                .map(SpeciesRow::id)
                .orElse(null);
    }
}

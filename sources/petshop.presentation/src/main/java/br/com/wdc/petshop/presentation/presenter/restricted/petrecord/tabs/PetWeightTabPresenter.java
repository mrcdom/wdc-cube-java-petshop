package br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.api.pet.PetStructs.PetFields;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.api.pet.PetStructs.Weighing;
import br.com.wdc.petshop.api.pet.PetUpdate;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordTab;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetWeightTabScope.WeightPoint;

/** The pet record's Weight tab: the weighings come with the pet; a new one, or one removed, changes the pet. */
public class PetWeightTabPresenter extends ChildPresenter<PetshopApplication, PetRecordPresenter, PetWeightTabScope>
        implements PetRecordTab {

    /** The heaviest weighing, in kilos. */
    static final double MAX_KG = 200;

    private PetRow pet;

    private boolean submitted;

    public PetWeightTabPresenter(PetRecordPresenter owner) {
        super(owner, new PetWeightTabScope());
        var s = this.scope;
        s.readOnly.set(!PetStructs.WRITERS.contains(owner.profile()));
        s.newDate.set(LocalDate.now(this.app.clock())
                .toString());
        s.onSyncDate.bind(this::onSyncDate);
        s.onSyncKg.bind(this::onSyncKg);
        s.onAdd.bind(this::onAdd);
        s.onRemove.bind(this::onRemove);
    }

    @Override
    public void enter(boolean created) {
        // the weighings come with the pet
    }

    @Override
    public void showPet(PetRow pet) {
        this.pet = pet;
        this.scope.points.set(pet.weights()
                .stream()
                .sorted(Comparator.comparing(Weighing::date))
                .map(weighing -> new WeightPoint(weighing.date(), weighing.grams()))
                .toList());
    }

    private void onSyncDate(String text) {
        this.scope.newDate.setSilently(text == null ? "" : text.trim());
        mark();
    }

    private void onSyncKg(String text) {
        var typed = text == null ? "" : text;
        this.scope.newKg.setSilently(typed.length() > 8 ? typed.substring(0, 8) : typed);
        mark();
    }

    private void onAdd() {
        var s = this.scope;
        this.submitted = true;
        mark();
        var grams = gramsOf(s.newKg.get());
        var date = dayOf(s.newDate.get());
        if (this.pet == null || Boolean.TRUE.equals(s.readOnly.get()) || grams == null || date == null) {
            return;
        }
        var day = date.toString();
        var weights = new ArrayList<Weighing>();
        this.pet.weights()
                .stream()
                .filter(weighing -> !weighing.date()
                        .equals(day))
                .forEach(weights::add);
        weights.add(new Weighing(day, grams));
        if (save(weights)) {
            s.newKg.set("");
            this.submitted = false;
            mark();
        }
    }

    private void onRemove(String date) {
        if (this.pet == null || Boolean.TRUE.equals(this.scope.readOnly.get()) || date == null) {
            return;
        }
        save(this.pet.weights()
                .stream()
                .filter(weighing -> !weighing.date()
                        .equals(date))
                .toList());
    }

    private boolean save(List<Weighing> weights) {
        var s = this.scope;
        var row = this.pet;
        s.error.clear();
        try {
            var saved = this.app.actions()
                    .run(new PetUpdate().withPetId(row.id())
                            .withFields(new PetFields(row.customerId(), row.name(), row.speciesId(), row.breedId(), row
                                    .size(), row.sex(), row.coat(), row.birth(), row.neutered(), row.allergies(),
                                    weights, row.photos()
                                            .stream()
                                            .map(photo -> photo.id())
                                            .toList(),
                                    row.mainPhotoId(), row.fatherId(), row.motherId())))
                    .pet();
            this.owner.petChanged(saved);
            return true;
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            s.error.set(1, ApiErrorMessages.of(refused));
            return false;
        }
    }

    private void mark() {
        var s = this.scope;
        var kg = s.newKg.get()
                .trim();
        s.kgError.set(kg.isEmpty() ? (this.submitted ? Messages.petsWeightKgRequired() : null)
                : gramsOf(kg) == null ? Messages.petsWeightKgInvalid() : null);
        s.dateError.set(this.submitted && dayOf(s.newDate.get()) == null ? Messages.petsWeightDateRequired() : null);
    }

    /**
     * The grams of the kilos typed, in the language's way ("12,5" in pt-BR and it-IT, "12.5" in en-US); {@code null}
     * when it is no weight from 0 to 200 kg.
     */
    Integer gramsOf(String typed) {
        var text = typed == null ? "" : typed.trim();
        if (text.isEmpty()) {
            return null;
        }
        var language = this.app.clientLocale()
                .language();
        var comma = language != null && !language.startsWith("en");
        var normalized = comma ? text.replace(".", "")
                .replace(',', '.') : text.replace(",", "");
        try {
            var kg = Double.parseDouble(normalized);
            return kg > 0 && kg <= MAX_KG ? (int) Math.round(kg * 1000) : null;
        } catch (NumberFormatException wrong) {
            return null;
        }
    }

    private static LocalDate dayOf(String text) {
        try {
            return text == null || text.isEmpty() ? null : LocalDate.parse(text);
        } catch (DateTimeParseException wrong) {
            return null;
        }
    }
}

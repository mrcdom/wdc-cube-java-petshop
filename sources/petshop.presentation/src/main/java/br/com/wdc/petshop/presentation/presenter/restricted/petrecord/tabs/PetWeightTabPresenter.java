package br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.FormChecks;
import br.com.wdc.petshop.api.file.FileStructs.FileSummary;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.api.pet.PetStructs.PetFields;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.api.pet.PetStructs.Weighing;
import br.com.wdc.petshop.api.pet.PetUpdate;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.i18n.TypedNumbers;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.IsoTimes;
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

    /** The new weighing's checks. */
    private final FormChecks<Message> form;

    public PetWeightTabPresenter(PetRecordPresenter owner) {
        super(owner, new PetWeightTabScope());
        this.form = checksOf(this.scope);
        var s = this.scope;
        s.readOnly.set(!PetStructs.WRITERS.contains(owner.profile()));
        s.newDate.set(this.app.today());
        s.newKg.onInput(this::onNewKg);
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

    private void onNewKg(String text) {
        if (text != null && text.length() > 8) {
            this.scope.newKg.set(text.substring(0, 8));
        }
    }

    private void onAdd() {
        var s = this.scope;
        this.form.submit();
        var grams = gramsOf(s.newKg.get());
        var date = s.newDate.get();
        if (this.pet == null || Boolean.TRUE.equals(s.readOnly.get()) || grams == null || date == null) {
            return;
        }
        var day = date.toString();
        var weights = new ArrayList<Weighing>();
        this.pet.weights()
                .stream()
                .filter(weighing -> !date.equals(IsoTimes.day(weighing.date())))
                .forEach(weights::add);
        weights.add(new Weighing(day, grams));
        if (save(weights)) {
            s.newKg.set("");
            this.form.reset();
        }
    }

    private void onRemove(LocalDate date) {
        if (this.pet == null || Boolean.TRUE.equals(this.scope.readOnly.get()) || date == null) {
            return;
        }
        save(this.pet.weights()
                .stream()
                .filter(weighing -> !date.equals(IsoTimes.day(weighing.date())))
                .toList());
    }

    private boolean save(List<Weighing> weights) {
        var s = this.scope;
        var row = this.pet;
        s.error.clear();
        try {
            var saved = this.app.actions()
                    .run(new PetUpdate()
                            .withPetId(row.id())
                            .withFields(new PetFields(row.customerId(), row.name(), row.speciesId(), row.breedId(), row
                                    .size(), row.sex(), row.coat(), row.birth(), row.neutered(), row.allergies(),
                                    weights, row.photos()
                                            .stream()
                                            .map(FileSummary::id)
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

    /** The kilos' check (at once a wrong number, once submitted a missing one) and the day's (once submitted). */
    private FormChecks<Message> checksOf(PetWeightTabScope s) {
        return new FormChecks<Message>(s).onSubmit(s.newKg, kg -> kg.isBlank() ? Messages.petsWeightKgRequired() : null)
                .atOnce(s.newKg, kg -> !kg.isBlank() && gramsOf(kg.strip()) == null ? Messages.petsWeightKgInvalid()
                        : null)
                .onSubmit(s.newDate, date -> date == null ? Messages.petsWeightDateRequired() : null);
    }

    /**
     * The grams of the kilos typed, in the language's way ("12,5" in pt-BR and it-IT, "12.5" in en-US); {@code null}
     * when it is no weight from 0 to 200 kg.
     */
    Integer gramsOf(String typed) {
        var kg = TypedNumbers.of(typed, this.app.language());
        return kg != null && kg.signum() > 0 && kg.compareTo(BigDecimal.valueOf(MAX_KG)) <= 0 ? kg.movePointRight(3)
                .setScale(0, RoundingMode.HALF_UP)
                .intValueExact() : null;
    }

}

package br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.api.pet.PetStructs.VaccineRow;
import br.com.wdc.petshop.api.pet.VaccineQuery;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordTab;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetSummaryTabScope.Facts;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetSummaryTabScope.VaccineSummary;

/** The pet record's Summary tab: the pet at a glance, and its next dose from its vaccines, loaded once. */
public class PetSummaryTabPresenter extends ChildPresenter<PetshopApplication, PetRecordPresenter, PetSummaryTabScope>
        implements PetRecordTab {

    private final Prop<Long> loadedFor = state("loadedFor");

    private final Delivery<Loaded> load = this.<Loaded>delivery(this::loaded, this::loadFailed)
            .complementary();

    private record Loaded(long petId, List<VaccineRow> vaccines) {
    }

    public PetSummaryTabPresenter(PetRecordPresenter owner) {
        super(owner, new PetSummaryTabScope());
    }

    @Override
    public void enter(boolean created) {
        var petId = this.owner.petId();
        if (petId == null || petId.equals(this.loadedFor.get())) {
            return;
        }
        this.loadedFor.set(petId);
        this.scope.vaccines.set(VaccineSummary.LOADING);
        this.load.start(() -> new Loaded(petId, this.app.actions()
                .run(new VaccineQuery().withPetId(petId))
                .vaccines()));
    }

    @Override
    public void showPet(PetRow pet) {
        var facts = new Facts();
        facts.name = pet.name();
        facts.speciesName = pet.speciesName();
        facts.breedName = pet.breedName();
        facts.size = pet.size();
        facts.sex = pet.sex();
        facts.neutered = pet.neutered();
        facts.birth = pet.birth();
        facts.coat = pet.coat();
        facts.allergies = pet.allergies();
        facts.customerName = pet.customerName();
        var last = pet.weights()
                .isEmpty() ? null
                        : pet.weights()
                                .get(pet.weights()
                                        .size() - 1);
        facts.weightGrams = last == null ? null : last.grams();
        facts.weightDate = last == null ? null : last.date();
        var main = pet.photos()
                .stream()
                .filter(photo -> Objects.equals(photo.id(), pet.mainPhotoId()))
                .findFirst()
                .orElse(null);
        facts.picture = this.app.pictures()
                .pet(pet.id(), main == null ? null : main.id(), main == null ? null : main.type());
        this.scope.pet.set(facts);
    }

    /** The vaccines were saved on their tab: the next dose follows, with no load of its own. */
    public void vaccinesChanged(long petId, List<VaccineRow> vaccines) {
        this.loadedFor.set(petId);
        this.load.cancel();
        show(vaccines);
    }

    private void loaded(Loaded loaded) {
        if (Objects.equals(loaded.petId(), this.owner.petId())) {
            show(loaded.vaccines());
        }
    }

    /** The failure is no "no vaccines": coming back to the tab tries again. */
    private void loadFailed(Exception caught) {
        this.loadedFor.set(null);
        this.scope.vaccines.set(VaccineSummary.FAILED);
        this.scope.overdue.set(false);
    }

    private void show(List<VaccineRow> vaccines) {
        var next = nextDose(vaccines);
        var s = this.scope;
        if (next != null) {
            s.vaccines.set(VaccineSummary.NEXT);
        } else {
            s.vaccines.set(vaccines.isEmpty() ? VaccineSummary.NONE : VaccineSummary.NO_PENDING);
        }
        s.nextVaccine.set(next == null ? null : next.name());
        s.nextDate.set(next == null ? null : next.next());
        s.overdue.set(next != null && LocalDate.parse(next.next())
                .isBefore(this.app.today()));
    }

    /** The nearest dose still to give: of each vaccine, the latest application's. */
    static VaccineRow nextDose(List<VaccineRow> vaccines) {
        var latest = new HashMap<String, VaccineRow>();
        for (var vaccine : vaccines) {
            var known = latest.get(vaccine.name());
            if (known == null || known.date()
                    .compareTo(vaccine.date()) < 0) {
                latest.put(vaccine.name(), vaccine);
            }
        }
        return latest.values()
                .stream()
                .filter(vaccine -> vaccine.next() != null && !vaccine.next()
                        .isEmpty())
                .min(Comparator.comparing(VaccineRow::next))
                .orElse(null);
    }
}

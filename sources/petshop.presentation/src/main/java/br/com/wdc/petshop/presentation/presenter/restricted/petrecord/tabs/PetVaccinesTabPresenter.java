package br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.api.pet.PetStructs.VaccineFields;
import br.com.wdc.petshop.api.pet.PetStructs.VaccineRow;
import br.com.wdc.petshop.api.pet.VaccineQuery;
import br.com.wdc.petshop.api.pet.VaccineReplace;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordTab;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetVaccinesTabScope.VaccineLine;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetVaccinesTabScope.VaccineStatus;

/**
 * The pet record's Vaccines tab: the card is a draft (rows added, changed, deleted) until it is saved, which replaces
 * the pet's vaccines at once; the summary's next dose follows.
 */
public class PetVaccinesTabPresenter
        extends ChildPresenter<PetshopApplication, PetRecordPresenter, PetVaccinesTabScope> implements PetRecordTab {

    /** Days before the next dose in which it shows as due soon. */
    static final int SOON_DAYS = 30;

    /** The key of a row being added. */
    static final String NEW_ROW = "new";

    private Long loadedFor;

    /** The card as saved, for undoing. */
    private List<VaccineLine> saved = List.of();

    /** New rows' keys: {@code n1}, {@code n2}... */
    private int nextKey = 1;

    private final Delivery<Loaded> load = this.<Loaded>delivery(this::loaded, this::loadFailed)
            .complementary();

    private record Loaded(long petId, List<VaccineRow> vaccines) {
    }

    public PetVaccinesTabPresenter(PetRecordPresenter owner) {
        super(owner, new PetVaccinesTabScope());
        var s = this.scope;
        s.readOnly.set(!PetStructs.WRITERS.contains(owner.profile()));
        s.onAdd.bind(this::onAdd);
        s.onEdit.bind(this::onEdit);
        s.onSyncEditName.bind(this::onSyncEditName);
        s.onSyncEditDate.bind(this::onSyncEditDate);
        s.onSyncEditBatch.bind(this::onSyncEditBatch);
        s.onSyncEditNext.bind(this::onSyncEditNext);
        s.onApply.bind(this::onApply);
        s.onCancelEdit.bind(this::onCancelEdit);
        s.onDelete.bind(this::onDelete);
        s.onSave.bind(this::onSave);
        s.onDiscard.bind(this::onDiscard);
        s.onRetry.bind(this::onRetry);
    }

    @Override
    public void enter(boolean created) {
        var petId = this.owner.petId();
        if (petId != null && !petId.equals(this.loadedFor)) {
            reload(petId);
        }
    }

    @Override
    public void showPet(PetRow pet) {
        // the vaccines come in a load of their own
    }

    // :: The row editor

    private void onAdd() {
        if (!Boolean.TRUE.equals(this.scope.readOnly.get())) {
            edit(NEW_ROW, "", LocalDate.now(this.app.clock())
                    .toString(), "", "");
        }
    }

    private void onEdit(String key) {
        if (Boolean.TRUE.equals(this.scope.readOnly.get())) {
            return;
        }
        this.scope.rows.get()
                .stream()
                .filter(row -> row.key.equals(key))
                .findFirst()
                .ifPresent(row -> edit(row.key, row.name, row.date, row.batch, row.next == null ? "" : row.next));
    }

    private void edit(String key, String name, String date, String batch, String next) {
        var s = this.scope;
        s.editing.set(key);
        s.editName.set(name);
        s.editDate.set(date);
        s.editBatch.set(batch);
        s.editNext.set(next);
        s.editError.set(null);
    }

    private void onSyncEditName(String text) {
        this.scope.editName.setSilently(text == null ? "" : text);
    }

    private void onSyncEditDate(String text) {
        this.scope.editDate.setSilently(text == null ? "" : text.trim());
    }

    private void onSyncEditBatch(String text) {
        this.scope.editBatch.setSilently(text == null ? "" : text);
    }

    private void onSyncEditNext(String text) {
        this.scope.editNext.setSilently(text == null ? "" : text.trim());
    }

    /** The row goes into the card when it is right; what is wrong shows in the editor. */
    private void onApply() {
        var s = this.scope;
        var key = s.editing.get();
        if (key == null) {
            return;
        }
        var name = s.editName.get()
                .trim();
        var date = dayOf(s.editDate.get());
        var next = s.editNext.get()
                .isEmpty() ? null : dayOf(s.editNext.get());
        Message wrong = name.isEmpty() ? Messages.petsVaccinesNameRequired()
                : date == null ? Messages.petsVaccinesDateRequired()
                        : !s.editNext.get()
                                .isEmpty() && (next == null || next.isBefore(date)) ? Messages.petsVaccinesNextBefore()
                                        : null;
        if (wrong != null) {
            s.editError.set(wrong);
            return;
        }
        var rows = new ArrayList<>(s.rows.get());
        var batch = s.editBatch.get()
                .trim();
        var nextText = next == null ? null : next.toString();
        if (NEW_ROW.equals(key)) {
            rows.add(line("n" + this.nextKey++, null, name, date.toString(), batch, nextText));
        } else {
            for (var i = 0; i < rows.size(); i++) {
                if (rows.get(i).key.equals(key)) {
                    rows.set(i, line(key, rows.get(i).id, name, date.toString(), batch, nextText));
                }
            }
        }
        s.editing.set(null);
        s.editError.set(null);
        show(rows, true);
    }

    private void onCancelEdit() {
        this.scope.editing.set(null);
        this.scope.editError.set(null);
    }

    private void onDelete(String key) {
        if (Boolean.TRUE.equals(this.scope.readOnly.get()) || key == null) {
            return;
        }
        if (key.equals(this.scope.editing.get())) {
            onCancelEdit();
        }
        show(this.scope.rows.get()
                .stream()
                .filter(row -> !row.key.equals(key))
                .toList(), true);
    }

    // :: Saving

    private void onSave() {
        var s = this.scope;
        var petId = this.loadedFor;
        if (petId == null || Boolean.TRUE.equals(s.readOnly.get()) || !Boolean.TRUE.equals(s.dirty.get())) {
            return;
        }
        s.saveError.clear();
        try {
            var vaccines = this.app.actions()
                    .run(new VaccineReplace().withPetId(petId)
                            .withVaccines(s.rows.get()
                                    .stream()
                                    .map(row -> new VaccineFields(row.id, row.name, row.date, row.batch, row.next))
                                    .toList()))
                    .vaccines();
            apply(vaccines);
            this.owner.vaccinesSaved(petId, vaccines);
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            s.saveError.set(1, ApiErrorMessages.of(refused));
        }
    }

    private void onDiscard() {
        onCancelEdit();
        show(this.saved, false);
    }

    private void onRetry() {
        var petId = this.owner.petId();
        if (petId != null) {
            reload(petId);
        }
    }

    // :: Loading

    private void reload(long petId) {
        this.loadedFor = petId;
        this.scope.loading.set(true);
        this.load.start(() -> new Loaded(petId, this.app.actions()
                .run(new VaccineQuery().withPetId(petId))
                .vaccines()));
    }

    private void loaded(Loaded loaded) {
        if (!Objects.equals(loaded.petId(), this.loadedFor)) {
            return;
        }
        this.scope.loading.set(false);
        this.scope.error.clear();
        apply(loaded.vaccines());
    }

    private void loadFailed(Exception caught) {
        this.loadedFor = null;
        this.scope.loading.set(false);
        this.scope.error.set(1, Messages.petsVaccinesLoadFailed(ApiErrorMessages.reasonOf(caught)));
    }

    private void apply(List<VaccineRow> vaccines) {
        this.saved = vaccines.stream()
                .map(vaccine -> line("v" + vaccine.id(), vaccine.id(), vaccine.name(), vaccine.date(), vaccine
                        .batch(), vaccine.next()))
                .toList();
        this.scope.saveError.clear();
        show(this.saved, false);
    }

    private void show(List<VaccineLine> rows, boolean dirty) {
        this.scope.rows.set(rows.stream()
                .sorted(Comparator.comparing((VaccineLine row) -> row.date)
                        .reversed())
                .toList());
        this.scope.dirty.set(dirty);
    }

    private VaccineLine line(String key, Long id, String name, String date, String batch, String next) {
        return new VaccineLine(key, id, name, date, batch, next, statusOf(next, LocalDate.now(this.app.clock())));
    }

    /** How the next dose stands on {@code today}. */
    static VaccineStatus statusOf(String next, LocalDate today) {
        if (next == null || next.isEmpty()) {
            return VaccineStatus.NO_BOOSTER;
        }
        var day = LocalDate.parse(next);
        if (day.isBefore(today)) {
            return VaccineStatus.OVERDUE;
        }
        return day.isAfter(today.plusDays(SOON_DAYS)) ? VaccineStatus.UP_TO_DATE : VaccineStatus.DUE_SOON;
    }

    private static LocalDate dayOf(String text) {
        try {
            return text == null || text.isEmpty() ? null : LocalDate.parse(text);
        } catch (DateTimeParseException wrong) {
            return null;
        }
    }
}

package br.com.wdc.petshop.presentation.presenter.restricted.schedule.visit;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.api.visit.VisitEventCreate;
import br.com.wdc.petshop.api.visit.VisitGet;
import br.com.wdc.petshop.api.visit.VisitStructs;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitChanges;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitEventFields;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitStatus;
import br.com.wdc.petshop.api.visit.VisitUpdate;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.pets.detail.PetDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.ScheduleKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.SchedulePresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.visit.ScheduleVisitScope.TimelineItem;

/**
 * A visit, in a dialog over the schedule: the card clicked shows at once, and the visit is read for its timeline (from
 * a pasted link, read before it shows). Its status moves as the status machine allows, and its notes are saved; either
 * tells the schedule.
 */
public class ScheduleVisitPresenter extends AbstractCubePresenter<PetshopApplication, ScheduleVisitScope> {

    /** Who moves the status and saves the notes. */
    public static final Set<Profile> EDITORS = Set.of(Profile.MANAGER, Profile.RECEPTIONIST, Profile.VETERINARIAN,
            Profile.GROOMER);

    /** The modal layer, from the level above on each trip: the release takes the dialog away. */
    private ScopeSlot modalSlot;

    private SchedulePresenter owner;

    /** The visit read last, or on its way (rule 17). */
    private final Prop<Long> requested = state("requested");

    private final Delivery<VisitRow> load = this.<VisitRow>delivery(this::loaded, this::loadFailed);

    public ScheduleVisitPresenter(PetshopApplication app) {
        super(app, new ScheduleVisitScope());
        var s = this.scope;
        s.onClose.bind(this::onClose);
        s.onAdvance.bind(this::onAdvance);
        s.onSaveNotes.bind(this::onSaveNotes);
        s.onOpenPet.bind(this::onOpenPet);
        s.onRetry.bind(this::onRetry);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new ScheduleVisitKeys(this.app, intent);
        var id = keys.visit();
        if (id == null) {
            // no visit, no dialog: the schedule, with what the address brought of it
            this.app.flip(ScheduleKeys.PLACE, intent);
            return false;
        }
        this.owner = keys.owner();
        var s = this.scope;
        if (initialization) {
            var profile = this.app.getProfile();
            s.canEdit.set(profile != null && EDITORS.contains(profile.profile()));
        }
        var shown = s.visit.get();
        s.visit.set(id);
        if (!id.equals(shown)) {
            // another visit in the same dialog: the draft of the one before does not pass to it
            s.notesDraft.set("");
            s.notes.set("");
            s.failure.set(null);
            // the row the address brought, else the one the schedule has at hand
            var row = keys.row();
            if (row == null || !id.equals(row.id())) {
                row = this.owner == null ? null : this.owner.visitInHand(id);
            }
            if (row != null) {
                show(row);
            } else {
                s.start.set("");
            }
        }
        this.modalSlot = keys.modalSlot();
        this.modalSlot.setScope(s);
        if (!id.equals(this.requested.get())) {
            read(id);
        }
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new ScheduleVisitKeys(this.app, intent).withVisit(this.scope.visit.get());
    }

    /** Only while the layer still shows this dialog: from one dialog to another, the next one holds it already. */
    @Override
    public void release() {
        if (this.modalSlot != null && this.app.getRootScope().modal.get() == this.scope) {
            this.modalSlot.setScope(null);
        }
        super.release();
    }

    // :: Events

    /** Back to the schedule, in place of the dialog. */
    private void onClose() {
        new ScheduleKeys(this.app).flipReplacing();
    }

    private void onAdvance(VisitStatus status) {
        var s = this.scope;
        var id = s.visit.get();
        if (id == null || status == null || !s.status.get()
                .next()
                .contains(status)) {
            return;
        }
        try {
            show(this.app.actions()
                    .run(new VisitEventCreate()
                            .withVisitId(id)
                            .withEvent(new VisitEventFields(status, "")))
                    .visit());
            s.failure.set(null);
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            s.failure.set(ApiErrorMessages.of(refused));
            read(id);
        }
        tellTheSchedule();
    }

    private void onSaveNotes() {
        var s = this.scope;
        var id = s.visit.get();
        var draft = s.notesDraft.get()
                .strip();
        if (id == null || draft.equals(s.notes.get()
                .strip()) || draft.length() > VisitStructs.NOTES_MAX) {
            return;
        }
        try {
            var row = this.app.actions()
                    .run(new VisitUpdate()
                            .withVisitId(id)
                            .withChanges(new VisitChanges(null, null, List.of(), draft)))
                    .visit();
            s.notesDraft.set(row.notes());
            show(row);
            s.failure.set(null);
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            s.failure.set(ApiErrorMessages.of(refused));
            return;
        }
        tellTheSchedule();
    }

    private void onOpenPet() {
        var petId = this.scope.petId.get();
        if (petId != null) {
            new PetDetailKeys(this.app).withPetId(petId)
                    .flip();
        }
    }

    private void onRetry() {
        var id = this.scope.visit.get();
        if (id != null) {
            read(id);
        }
    }

    private void tellTheSchedule() {
        if (this.owner != null) {
            this.owner.refresh();
        }
    }

    // :: Loading

    private void read(Long id) {
        this.requested.set(id);
        this.scope.loading.set(true);
        this.load.start(() -> this.app.actions()
                .run(new VisitGet().withVisitId(id))
                .visit());
    }

    private void loaded(VisitRow row) {
        this.scope.loading.set(false);
        if (Objects.equals(row.id(), this.scope.visit.get())) {
            show(row);
        }
    }

    private void loadFailed(Exception caught) {
        var id = this.requested.get();
        this.requested.set(null);
        this.scope.loading.set(false);
        this.scope.failure.set(caught instanceof ApiException refused && refused.code()
                .equals(VisitStructs.Error.VISIT_NOT_FOUND.code()) ? Messages.scheduleVisitNotFound(id)
                        : Messages.scheduleVisitOpenFailed(ApiErrorMessages.reasonOf(caught)));
    }

    /** The visit's row; the draft follows what is saved, unless the user was writing. */
    private void show(VisitRow row) {
        var s = this.scope;
        var untouched = s.notesDraft.get()
                .strip()
                .equals(s.notes.get()
                        .strip());
        s.petId.set(row.petId());
        s.petName.set(row.petName());
        s.customerName.set(row.customerName());
        s.professionalName.set(row.professionalName());
        s.serviceNames.set(row.serviceNames());
        s.start.set(row.start());
        s.end.set(row.end());
        s.status.set(row.status());
        s.color.set(row.color());
        s.price.set(row.price());
        s.picture.set(row.petId() == null ? null
                : this.app.pictures()
                        .pet(row.petId(), null, null));
        s.notes.set(row.notes());
        if (untouched) {
            s.notesDraft.set(row.notes());
        }
        var timeline = new ArrayList<TimelineItem>();
        for (var i = row.events()
                .size() - 1; i >= 0; i--) {
            var event = row.events()
                    .get(i);
            timeline.add(new TimelineItem(event.status(), event.at(), event.userName(), event.note()));
        }
        s.timeline.set(List.copyOf(timeline));
        s.steps.set(row.status()
                .next());
    }
}

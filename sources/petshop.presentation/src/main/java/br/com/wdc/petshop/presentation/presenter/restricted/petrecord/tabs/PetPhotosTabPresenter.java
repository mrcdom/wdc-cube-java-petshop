package br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.ChosenFile;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.petshop.api.file.FileStructs.FileSummary;
import br.com.wdc.petshop.api.pet.PetPhotoCreate;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.api.pet.PetStructs.PetFields;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.api.pet.PetUpdate;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.component.picture.ChosenFiles;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordTab;
import br.com.wdc.petshop.presentation.presenter.restricted.structs.FileItem;

/**
 * The pet record's Photos tab: photos sent as the user chooses them (read from the client and stored off the turn of
 * the actions), the main one chosen, one removed; each change is the pet's, and the header follows.
 */
public class PetPhotosTabPresenter extends ChildPresenter<PetshopApplication, PetRecordPresenter, PetPhotosTabScope>
        implements PetRecordTab {

    private PetRow pet;

    private final Delivery<PetRow> upload = this.<PetRow>delivery(this::uploaded, this::uploadFailed);

    public PetPhotosTabPresenter(PetRecordPresenter owner) {
        super(owner, new PetPhotosTabScope());
        var s = this.scope;
        s.canUpload.set(PetStructs.PHOTOGRAPHERS.contains(owner.profile()));
        s.onUpload.bind(this::onUpload);
        s.onMain.bind(this::onMain);
        s.onRemove.bind(this::onRemove);
    }

    @Override
    public void enter(boolean created) {
        // the photos come with the pet
    }

    @Override
    public void showPet(PetRow pet) {
        this.pet = pet;
        var pictures = this.app.pictures();
        this.scope.photos.set(pet.photos()
                .stream()
                .map(photo -> FileItem.of(photo, pictures))
                .toList());
        this.scope.mainPhotoId.set(pet.mainPhotoId());
        this.scope.portrait.set(pictures.pet(pet.id(), null, null));
    }

    private void onUpload(List<ChosenFile> files) {
        var shown = this.pet;
        if (shown == null || !Boolean.TRUE.equals(this.scope.canUpload.get()) || files == null || files.isEmpty()) {
            return;
        }
        this.scope.error.clear();
        this.scope.uploading.set(true);
        var chosen = ChosenFiles.ask(this.app, files);
        var actions = this.app.actions();
        var petId = shown.id();
        this.upload.start(() -> actions.run(new PetPhotoCreate()
                .withPetId(petId)
                .withFiles(chosen.read()))
                .pet());
    }

    private void uploaded(PetRow row) {
        this.scope.uploading.set(false);
        this.owner.petChanged(row);
    }

    private void uploadFailed(Exception caught) {
        this.scope.uploading.set(false);
        if (caught instanceof ApiException refused && ApiErrorMessages.isTheRequests(refused)) {
            this.scope.error.set(1, ApiErrorMessages.of(refused));
            return;
        }
        // unexpected: alerted as an action's failure is
        onActionFailure(caught);
    }

    private void onMain(Long fileId) {
        var shown = this.pet;
        if (shown == null || fileId == null || Objects.equals(fileId, shown.mainPhotoId())) {
            return;
        }
        save(photoIdsOf(shown), fileId);
    }

    /** The main one removed, the first left takes its place. */
    private void onRemove(Long fileId) {
        var shown = this.pet;
        if (shown == null || fileId == null) {
            return;
        }
        var left = photoIdsOf(shown).stream()
                .filter(id -> !id.equals(fileId))
                .toList();
        var main = shown.mainPhotoId();
        if (Objects.equals(main, fileId)) {
            main = left.isEmpty() ? null : left.get(0);
        }
        save(left, main);
    }

    private void save(List<Long> photoIds, Long mainPhotoId) {
        var row = this.pet;
        if (!Boolean.TRUE.equals(this.scope.canUpload.get())) {
            return;
        }
        this.scope.error.clear();
        try {
            this.owner.petChanged(this.app.actions()
                    .run(new PetUpdate()
                            .withPetId(row.id())
                            .withFields(new PetFields(row.customerId(), row.name(), row.speciesId(), row.breedId(), row
                                    .size(), row.sex(), row.coat(), row.birth(), row.neutered(), row.allergies(),
                                    row
                                            .weights(),
                                    photoIds, mainPhotoId, row.fatherId(), row.motherId())))
                    .pet());
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            this.scope.error.set(2, ApiErrorMessages.of(refused));
        }
    }

    private static List<Long> photoIdsOf(PetRow pet) {
        return pet.photos()
                .stream()
                .map(FileSummary::id)
                .toList();
    }
}

package br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.owasp.html.Encoding;
import org.owasp.html.HtmlPolicyBuilder;
import org.owasp.html.PolicyFactory;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.ChosenFile;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.api.file.FileCreate;
import br.com.wdc.petshop.api.file.FileStructs.FileSummary;
import br.com.wdc.petshop.api.pet.MedicalNoteCreate;
import br.com.wdc.petshop.api.pet.MedicalNoteCreate.NewMedicalNote;
import br.com.wdc.petshop.api.pet.MedicalNoteQuery;
import br.com.wdc.petshop.api.pet.MedicalNoteQuery.MedicalNoteRow;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.TypedText;
import br.com.wdc.petshop.presentation.component.picture.ChosenFiles;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordTab;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetNotesTabScope.NoteItem;
import br.com.wdc.petshop.presentation.presenter.restricted.structs.FileItem;

/**
 * The pet record's Medical notes tab: the notes, and a new one with its attachments, each stored as the user chooses it
 * (read from the client and stored off the turn of the actions).
 */
public class PetNotesTabPresenter extends ChildPresenter<PetshopApplication, PetRecordPresenter, PetNotesTabScope>
        implements PetRecordTab {

    /** No markup: what is left of a note is its text. */
    private static final PolicyFactory TEXT_ONLY = new HtmlPolicyBuilder().toFactory();

    /** The longest note the editor keeps. */
    static final int MAX_DRAFT = 50_000;

    private final Prop<Long> loadedFor = state("loadedFor");

    private final Delivery<Loaded> load = this.<Loaded>delivery(this::loaded, this::loadFailed)
            .complementary();

    private final Delivery<List<FileSummary>> attach = this.<List<FileSummary>>delivery(this::attached,
            this::attachFailed);

    private record Loaded(long petId, List<MedicalNoteRow> notes) {
    }

    public PetNotesTabPresenter(PetRecordPresenter owner) {
        super(owner, new PetNotesTabScope());
        var s = this.scope;
        s.canWrite.set(PetStructs.NOTE_WRITERS.contains(owner.profile()));
        s.onAttach.bind(this::onAttach);
        s.onRemoveAttachment.bind(this::onRemoveAttachment);
        s.onSave.bind(this::onSave);
        s.onDiscard.bind(this::onDiscard);
        s.onRetry.bind(this::onRetry);
    }

    @Override
    public void enter(boolean created) {
        var petId = this.owner.petId();
        if (petId != null && !petId.equals(this.loadedFor.get())) {
            reload(petId);
        }
    }

    @Override
    public void showPet(PetRow pet) {
        // the notes come in a load of their own
    }

    /** Each file is read up to the largest one the server stores; the server judges its type. */
    private void onAttach(List<ChosenFile> files) {
        if (!Boolean.TRUE.equals(this.scope.canWrite.get()) || files == null || files.isEmpty()) {
            return;
        }
        this.scope.saveError.clear();
        this.scope.uploading.set(true);
        var chosen = ChosenFiles.ask(this.app, files);
        var actions = this.app.actions();
        this.attach.start(() -> actions.run(new FileCreate().withFiles(chosen.read()))
                .files());
    }

    private void attached(List<FileSummary> files) {
        this.scope.uploading.set(false);
        var pictures = this.app.pictures();
        var draft = new ArrayList<>(this.scope.draftAttachments.get());
        files.forEach(file -> draft.add(FileItem.of(file, pictures)));
        this.scope.draftAttachments.set(List.copyOf(draft));
    }

    /** A file refused (too large, of a type not accepted, gone from the client) shows next to the note. */
    private void attachFailed(Exception caught) {
        this.scope.uploading.set(false);
        if (caught instanceof ApiException refused && ApiErrorMessages.isTheRequests(refused)) {
            this.scope.saveError.set(1, ApiErrorMessages.of(refused));
            return;
        }
        // unexpected: alerted as an action's failure is
        onActionFailure(caught);
    }

    private void onRemoveAttachment(Long fileId) {
        this.scope.draftAttachments.set(this.scope.draftAttachments.get()
                .stream()
                .filter(item -> !Objects.equals(item.id, fileId))
                .toList());
    }

    private void onSave() {
        var s = this.scope;
        var petId = this.loadedFor.get();
        if (petId == null || !Boolean.TRUE.equals(s.canWrite.get()) || !hasText(draft())) {
            return;
        }
        s.saveError.clear();
        try {
            this.app.actions()
                    .run(new MedicalNoteCreate()
                            .withPetId(petId)
                            .withNote(new NewMedicalNote(draft(), s.draftAttachments.get()
                                    .stream()
                                    .map(item -> item.id)
                                    .toList())));
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            s.saveError.set(1, ApiErrorMessages.of(refused));
            return;
        }
        onDiscard();
        reload(petId);
    }

    private void onDiscard() {
        this.scope.draft.set("");
        this.scope.draftAttachments.set(List.of());
        this.scope.saveError.clear();
    }

    private void onRetry() {
        var petId = this.owner.petId();
        if (petId != null) {
            reload(petId);
        }
    }

    private void reload(long petId) {
        this.loadedFor.set(petId);
        this.scope.loading.set(true);
        this.load.start(() -> new Loaded(petId, this.app.actions()
                .run(new MedicalNoteQuery().withPetId(petId))
                .notes()));
    }

    private void loaded(Loaded loaded) {
        if (!Objects.equals(loaded.petId(), this.loadedFor.get())) {
            return;
        }
        this.scope.loading.set(false);
        this.scope.error.clear();
        var pictures = this.app.pictures();
        this.scope.notes.set(loaded.notes()
                .stream()
                .map(note -> {
                    var item = new NoteItem();
                    item.id = note.id();
                    item.date = note.date();
                    item.vetName = note.vetName();
                    item.html = note.html();
                    item.attachments = note.attachments()
                            .stream()
                            .map(file -> FileItem.of(file, pictures))
                            .toList();
                    return item;
                })
                .toList());
    }

    private void loadFailed(Exception caught) {
        this.loadedFor.set(null);
        this.scope.loading.set(false);
        this.scope.error.set(1, Messages.petsNotesLoadFailed(ApiErrorMessages.reasonOf(caught)));
    }

    /**
     * Whether the editor holds text: its empty markup is none (every entity read, {@code &#160;} as {@code &nbsp;}).
     */
    static boolean hasText(String html) {
        // a no-break space is no text, which isBlank() does not know
        return !Encoding.decodeHtml(TEXT_ONLY.sanitize(html == null ? "" : html), false)
                .replace('\u00A0', ' ')
                .isBlank();
    }

    /** The draft as it came with the save's event (a field read only then), at most {@link #MAX_DRAFT} letters. */
    private String draft() {
        return TypedText.cut(this.scope.draft.get(), MAX_DRAFT);
    }
}

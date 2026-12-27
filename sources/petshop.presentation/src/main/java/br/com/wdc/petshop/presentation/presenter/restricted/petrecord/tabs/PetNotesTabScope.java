package br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ChosenFile;
import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.presentation.presenter.restricted.structs.FileItem;

/**
 * The pet record's Medical notes tab: the notes, the most recent first, and a new one with its attachments (written by
 * a veterinarian or a manager).
 */
public class PetNotesTabScope extends Scope {

    public static final String CLASS_ID = "7a4f0c2d9b61";

    public final Prop<List<NoteItem>> notes = prop(List.of());

    public final Prop<Boolean> loading = prop(false);

    public final ErrorProp<Message> error = errorProp();

    /** The profile writes in the medical notes. */
    public final Prop<Boolean> canWrite = prop(false);

    /** The note being written: the editor's HTML. */
    public final Prop<String> draft = prop("");

    /** The attachments already stored for the note being written. */
    public final Prop<List<FileItem>> draftAttachments = prop(List.of());

    /** Attachments are on their way. */
    public final Prop<Boolean> uploading = prop(false);

    /** Why the last save, or attachment, was refused. */
    public final ErrorProp<Message> saveError = errorProp();

    /** What the editor holds, as it is typed. */
    public final EventOf<String> onSyncDraft = silentEventOf(1, FormParam.asString("p.html"));

    /** Attaches the files the user chose (a PDF, an image...). */
    public final EventOf<List<ChosenFile>> onAttach = eventOf(2, FormParam.files("p.files"));

    /** Takes an attachment out of the note being written. */
    public final EventOf<Long> onRemoveAttachment = eventOf(3, FormParam.asLong("p.fileId"));

    public final Event onSave = event(4);

    public final Event onDiscard = event(5);

    public final Event onRetry = event(6);

    /** A note of the record. */
    public static final class NoteItem {

        public Long id;

        /** When it was written, {@code YYYY-MM-DDTHH:MM}. */
        public String date;

        public String vetName;

        /** Sanitized by the server; the view sanitizes it again when it shows it. */
        public String html;

        public List<FileItem> attachments;

        public NoteItem() {
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof NoteItem that && Objects.equals(this.id, that.id) && Objects.equals(this.date,
                    that.date) && Objects.equals(this.vetName, that.vetName) && Objects.equals(this.html, that.html)
                    && Objects.equals(this.attachments, that.attachments);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.date, this.html);
        }
    }
}

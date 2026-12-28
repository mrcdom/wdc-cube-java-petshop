package br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/**
 * The pet record's Vaccines tab: the vaccination card, a draft (rows added, changed in the row editor, deleted) until
 * it is saved whole.
 */
public class PetVaccinesTabScope extends Scope {

    public static final String CLASS_ID = "c9f2a6d14e85";

    /** The card, the most recent application first. */
    public final Prop<List<VaccineLine>> rows = prop(List.of());

    public final Prop<Boolean> loading = prop(false);

    /** Shown, with no way to change it. */
    public final Prop<Boolean> readOnly = prop(false);

    /** Changed since it was loaded or saved. */
    public final Prop<Boolean> dirty = prop(false);

    public final Prop<Boolean> saving = prop(false);

    /** Why the card did not come. */
    public final ErrorProp<Message> error = errorProp();

    /** Why the last save was refused. */
    public final ErrorProp<Message> saveError = errorProp();

    /** The row being edited: its key, {@code new} for one being added; {@code null} when none. */
    public final Prop<String> editing = prop();

    public final Prop<String> editName = prop("");

    /** {@code YYYY-MM-DD}. */
    public final Prop<String> editDate = prop("");

    public final Prop<String> editBatch = prop("");

    /** {@code YYYY-MM-DD}; empty for none. */
    public final Prop<String> editNext = prop("");

    /** What is wrong with the row being edited. */
    public final Prop<Message> editError = prop();

    /** Starts a new row. */
    public final Event onAdd = event(1);

    /** Edits a row, by its key. */
    public final EventOf<String> onEdit = eventOf(2, FormParam.asString("p.key"));

    public final EventOf<String> onSyncEditName = silentEventOf(3, FormParam.asString("p.name"));

    public final EventOf<String> onSyncEditDate = silentEventOf(4, FormParam.asString("p.date"));

    public final EventOf<String> onSyncEditBatch = silentEventOf(5, FormParam.asString("p.batch"));

    public final EventOf<String> onSyncEditNext = silentEventOf(6, FormParam.asString("p.next"));

    /** The row being edited goes into the card. */
    public final Event onApply = event(7);

    public final Event onCancelEdit = event(8);

    /** Deletes a row, by its key. */
    public final EventOf<String> onDelete = eventOf(9, FormParam.asString("p.key"));

    /** Saves the card whole. */
    public final Event onSave = event(10);

    /** Undoes what was not saved. */
    public final Event onDiscard = event(11);

    public final Event onRetry = event(12);

    /** How a vaccine's next dose stands on a day. */
    public enum VaccineStatus {

        /** Further off than the days of "soon". */
        UP_TO_DATE,

        /** Within the days of "soon". */
        DUE_SOON,

        /** Its day gone. */
        OVERDUE,

        /** None to come. */
        NO_BOOSTER;
    }

    /** A vaccine of the card. */
    public static final class VaccineLine {

        /** The row's identity: {@code v<id>} saved, {@code n<n>} new. */
        public String key;

        /** The saved vaccine; {@code null} for a new row. */
        public Long id;

        public String name;

        /** When it was given, {@code YYYY-MM-DD}. */
        public String date;

        public String batch;

        /** The next dose, {@code YYYY-MM-DD}; {@code null} for none. */
        public String next;

        /** How its next dose stands. */
        public VaccineStatus status;

        public VaccineLine() {
        }

        public VaccineLine(String key, Long id, String name, String date, String batch, String next, VaccineStatus status) {
            this.key = key;
            this.id = id;
            this.name = name;
            this.date = date;
            this.batch = batch;
            this.next = next;
            this.status = status;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof VaccineLine that && Objects.equals(this.key, that.key) && Objects.equals(this.id,
                    that.id) && Objects.equals(this.name, that.name) && Objects.equals(this.date, that.date)
                    && Objects.equals(this.batch, that.batch) && Objects.equals(this.next, that.next) && Objects
                            .equals(this.status, that.status);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.key, this.id, this.name, this.date, this.batch, this.next, this.status);
        }
    }
}

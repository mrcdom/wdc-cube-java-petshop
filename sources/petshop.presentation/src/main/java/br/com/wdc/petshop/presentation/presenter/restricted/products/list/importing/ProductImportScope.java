package br.com.wdc.petshop.presentation.presenter.restricted.products.list.importing;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ChosenFile;
import br.com.wdc.framework.cube.DownloadProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/**
 * The import of a spreadsheet ({@link ProductImportPresenter}): the file chosen, how far the import got, what it did
 * (registered, changed, and the lines it did not take), and the template to download.
 */
public class ProductImportScope extends Scope {

    /** Where an import is. */
    public enum ImportPhase {

        /** The file not chosen yet. */
        CHOOSING,

        /** The rows going in. */
        IMPORTING,

        /** Every row read. */
        DONE,

        /** It stopped, and says why. */
        FAILED;
    }

    public static final String CLASS_ID = "256d54a00329";

    /** CHOOSING, IMPORTING, DONE or FAILED. */
    public final Prop<ImportPhase> phase = prop("phase", ImportPhase.CHOOSING);

    public final Prop<String> fileName = prop("fileName", "");

    /** How far it got, 0 to 100. */
    public final Prop<Integer> progress = prop("progress", 0);

    /** The lines done, and the lines there are. */
    public final Prop<Integer> rows = prop("rows", 0);

    public final Prop<Integer> total = prop("total", 0);

    public final Prop<Integer> created = prop("created", 0);

    public final Prop<Integer> updated = prop("updated", 0);

    /** The lines it did not take, the first 200. */
    public final Prop<List<ErrorRow>> errors = prop("errors", List.of());

    /** Why it failed, or that it was stopped (kept: a failed navigation does not take it back). */
    public final Prop<Message> failure = keptProp("failure", null);

    /** The template, to save once. */
    public final DownloadProp template = downloadProp("template");

    /** The spreadsheet chosen. */
    public final EventOf<ChosenFile> onFile = eventOf(1, FormParam.file("p.file"));

    /** The template spreadsheet. */
    public final Event onTemplate = event(2);

    /** Stops the import: nothing it wrote stays. */
    public final Event onStop = event(3);

    /** Another spreadsheet. */
    public final Event onRestart = event(4);

    /** Back to the list; an import on its way stops. */
    public final Event onClose = event(5);

    /** A line the import did not take */
    public static final class ErrorRow {

        /** Its number in the file */
        public Integer line;

        /** Why, in the user's language */
        public String message;

        public ErrorRow() {
        }

        public ErrorRow(Integer line, String message) {
            this.line = line;
            this.message = message;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof ErrorRow that && Objects.equals(this.line, that.line)
                    && Objects.equals(this.message, that.message);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.line, this.message);
        }
    }
}

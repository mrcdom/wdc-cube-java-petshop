package br.com.wdc.petshop.presentation.presenter;

import java.util.Objects;

import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.presentation.Appearances.Density;
import br.com.wdc.petshop.presentation.Appearances.FontFamily;
import br.com.wdc.petshop.presentation.Appearances.Theme;

/**
 * What the page draws ({@link RootPresenter}): the door (the sign-in) or the store's shell; a dialog place over it (the
 * tour, a record's dialog); the application's confirmations and alerts over everything; and the unexpected error of the
 * last action that failed, as a passing notice.
 */
public class RootScope extends Scope {

    public static final String CLASS_ID = "7a1c90e4b2d3";

    /** The scope of the level below: the account's door or the store's shell. */
    public final Prop<Scope> content = prop("content");

    /** The dialog place on screen, drawn over the content; {@code null} while there is none. */
    public final Prop<Scope> modal = prop("modal");

    /**
     * The confirmation or alert on screen (framework {@code Dialogs}), over the rest; {@code null} while there is none.
     * Kept: a failed navigation does not bring a dialog back.
     */
    public final Prop<Scope> dialog = keptProp("dialog", null);

    /** What the last unexpected error says. Kept: a failed navigation does not take back what the user was told. */
    public final Prop<Message> errorMessage = keptProp("errorMessage", null);

    /** Counts the unexpected errors: the view shows a notice each time it changes. Kept, as the message is. */
    public final Prop<Integer> errorSeq = keptProp("errorSeq", 0);

    /** The reader's appearance, which the page applies; kept in their browser ({@code Appearances}). */
    public final Prop<Appearance> appearance = prop("appearance");

    /** The reader's appearance: what the page applies */
    public static final class Appearance {

        /** The colours */
        public Theme theme;

        /** How close the elements sit */
        public Density density;

        /** The interface's font size in pixels; 0: the theme's */
        public Integer fontSize;

        /** The font */
        public FontFamily fontFamily;

        /** The language chosen (pt-BR, en-US, it-IT); null: the browser's */
        public String language;

        public Appearance() {
        }

        public Appearance(Theme theme, Density density, Integer fontSize, FontFamily fontFamily, String language) {
            this.theme = theme;
            this.density = density;
            this.fontSize = fontSize;
            this.fontFamily = fontFamily;
            this.language = language;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Appearance that && Objects.equals(this.theme, that.theme) && Objects.equals(
                    this.density, that.density) && Objects.equals(this.fontSize, that.fontSize)
                    && Objects.equals(
                            this.fontFamily, that.fontFamily)
                    && Objects.equals(this.language, that.language);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.theme, this.density, this.fontSize, this.fontFamily, this.language);
        }
    }
}

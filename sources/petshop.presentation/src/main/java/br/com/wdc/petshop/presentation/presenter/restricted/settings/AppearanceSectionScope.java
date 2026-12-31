package br.com.wdc.petshop.presentation.presenter.restricted.settings;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.presentation.Appearances.Density;
import br.com.wdc.petshop.presentation.Appearances.FontFamily;
import br.com.wdc.petshop.presentation.Appearances.Theme;

/**
 * The reader's appearance ({@link AppearanceSectionPresenter}): the choices on the form, applied only when asked. The
 * codes are {@code Appearances}' lists.
 */
public class AppearanceSectionScope extends Scope {

    public static final String CLASS_ID = "7ce0e8207078";

    public final Prop<Boolean> loading = prop("loading", false);

    public final Prop<Boolean> ready = prop("ready", true);

    public final ErrorProp<Message> error = errorProp("error");

    public final Event onRetry = event(1);

    /** How the last change went. */
    public final Prop<Message> message = keptProp("message", null);

    public final Prop<Boolean> messageIsError = keptProp("messageIsError", false);

    public final Prop<Boolean> saving = prop("saving", false);

    public final Prop<Theme> theme = prop("theme", Theme.LIGHT);

    public final Prop<Density> density = prop("density", Density.COMFORTABLE);

    /** In pixels; 0: the theme's. */
    public final Prop<Integer> fontSize = prop("fontSize", 0);

    public final Prop<FontFamily> fontFamily = prop("fontFamily", FontFamily.THEME);

    /** pt-BR, en-US or it-IT: the one chosen, else the page's. */
    public final Prop<String> language = prop("language", "en-US");

    public final EventOf<Theme> onTheme = eventOf(2, FormParam.asEnum("p.value", Theme.class));

    public final EventOf<Density> onDensity = eventOf(3, FormParam.asEnum("p.value", Density.class));

    public final EventOf<Integer> onFontSize = eventOf(4, FormParam.asInt("p.value"));

    public final EventOf<FontFamily> onFontFamily = eventOf(5, FormParam.asEnum("p.value", FontFamily.class));

    public final EventOf<String> onLanguage = eventOf(6, FormParam.asString("p.value"));

    /** Keeps the choices in the browser, and the page applies them (a new language reloads it). */
    public final Event onApply = event(7);

    /** Back to the default, applied. */
    public final Event onReset = event(8);
}

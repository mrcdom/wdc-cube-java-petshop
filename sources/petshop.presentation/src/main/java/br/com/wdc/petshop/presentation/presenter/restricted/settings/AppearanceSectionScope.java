package br.com.wdc.petshop.presentation.presenter.restricted.settings;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/**
 * The reader's appearance ({@link AppearanceSectionPresenter}): the choices on the form, applied only when asked. The
 * codes are {@code Appearances}' lists.
 */
public class AppearanceSectionScope extends Scope {

    public static final String CLASS_ID = "7ce0e8207078";

    public final Prop<Boolean> loading = prop(false);

    public final Prop<Boolean> ready = prop(true);

    public final ErrorProp<Message> error = errorProp();

    public final Event onRetry = event(1);

    /** How the last change went. */
    public final Prop<Message> message = keptProp(null);

    public final Prop<Boolean> messageIsError = keptProp(false);

    public final Prop<Boolean> saving = prop(false);

    /** light, dark or system. */
    public final Prop<String> theme = prop("light");

    /** comfortable or compact. */
    public final Prop<String> density = prop("comfortable");

    /** In pixels; 0: the theme's. */
    public final Prop<Integer> fontSize = prop(0);

    /** theme, arial, verdana, georgia or trebuchet. */
    public final Prop<String> fontFamily = prop("theme");

    /** pt-BR, en-US or it-IT: the one chosen, else the page's. */
    public final Prop<String> language = prop("en-US");

    public final EventOf<String> onTheme = eventOf(2, FormParam.asString("p.value"));

    public final EventOf<String> onDensity = eventOf(3, FormParam.asString("p.value"));

    public final EventOf<Integer> onFontSize = eventOf(4, FormParam.asInt("p.value"));

    public final EventOf<String> onFontFamily = eventOf(5, FormParam.asString("p.value"));

    public final EventOf<String> onLanguage = eventOf(6, FormParam.asString("p.value"));

    /** Keeps the choices in the browser, and the page applies them (a new language reloads it). */
    public final Event onApply = event(7);

    /** Back to the default, applied. */
    public final Event onReset = event(8);
}

package br.com.wdc.petshop.presentation.presenter.restricted.settings;

import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;

/**
 * The settings ({@link SettingsPresenter}): the section on show, and the scope of each one visited (they stay alive:
 * going back to one finds what was typed). A field per section, not a list: a new list would make the view draw again
 * the sections that did not change.
 */
public class SettingsScope extends Scope {

    public static final String CLASS_ID = "49eb2f899ee3";

    /** The section on show (from the address). */
    public final Prop<SettingsSection> section = prop("section", SettingsSection.UNIT);

    public final Prop<Scope> unit = prop("unit");

    public final Prop<Scope> hours = prop("hours");

    public final Prop<Scope> users = prop("users");

    public final Prop<Scope> appearance = prop("appearance");

    /** The unit the sections of a unit work on. */
    public final Prop<String> unitName = prop("unitName", "");

    public final EventOf<SettingsSection> onSelectSection = eventOf(1,
            FormParam.asEnum("p.section", SettingsSection.class));
}

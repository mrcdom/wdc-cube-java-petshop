package br.com.wdc.petshop.presentation.presenter.restricted;

import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/** What a section's placeholder draws ({@link SectionPresenter}): which section, and for which unit. */
public class SectionScope extends Scope {

    public static final String CLASS_ID = "5d27c8e1a6f3";

    /** The section's id (its icon's name). */
    public final Prop<String> section = prop("section", "");

    /** The section's name. */
    public final Prop<Message> title = prop("title");

    /** The unit being worked in. */
    public final Prop<Long> unitId = prop("unitId");
}

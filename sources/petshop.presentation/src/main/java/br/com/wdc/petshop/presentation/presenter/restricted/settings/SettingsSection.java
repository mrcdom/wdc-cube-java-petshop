package br.com.wdc.petshop.presentation.presenter.restricted.settings;

import br.com.wdc.petshop.presentation.Coded;

/** The settings' sections, in the menu's order; the first, the default, stays out of the address. */
public enum SettingsSection implements Coded {

    /** The unit's data. */
    UNIT("unit"),

    /** Its opening hours. */
    HOURS("hours"),

    /** Its users. */
    USERS("users"),

    /** The reader's appearance. */
    APPEARANCE("appearance");

    private final String code;

    SettingsSection(String code) {
        this.code = code;
    }

    @Override
    public String code() {
        return this.code;
    }
}

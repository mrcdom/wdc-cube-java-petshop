package br.com.wdc.petshop.presentation.presenter.restricted.settings;

/**
 * The settings' sections, in the menu's order; the first, the default, stays out of the address, which writes each by
 * its name in lower camel case.
 */
public enum SettingsSection {

    /** The unit's data. */
    UNIT,

    /** Its opening hours. */
    HOURS,

    /** Its users. */
    USERS,

    /** The reader's appearance. */
    APPEARANCE;
}

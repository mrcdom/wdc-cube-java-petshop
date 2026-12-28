package br.com.wdc.petshop.presentation.presenter.restricted.petrecord;

import br.com.wdc.framework.commons.lang.Coded;

/** A pet record's tabs, in the bar's order; the first, the default, stays out of the address. */
public enum PetTab implements Coded {

    /** The pet at a glance. */
    SUMMARY("summary"),

    /** Its registration. */
    DATA("data"),

    /** Its vaccines. */
    VACCINES("vaccines"),

    /** The veterinarians' notes. */
    MEDICAL_NOTES("medical_notes"),

    /** Its weight over time. */
    WEIGHT("weight"),

    /** Its parents and offspring. */
    PEDIGREE("pedigree"),

    /** Its photos. */
    PHOTOS("photos");

    private final String code;

    PetTab(String code) {
        this.code = code;
    }

    @Override
    public String code() {
        return this.code;
    }
}

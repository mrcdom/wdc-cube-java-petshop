package br.com.wdc.petshop.presentation.presenter.restricted.structs;

import java.io.Serializable;
import java.util.Objects;

/** A unit of the picker: its id and its label ("São Paulo (SP)"). */
public class UnitOption implements Serializable {

    private static final long serialVersionUID = 4810239925174381146L;

    public long id;

    public String label;

    public static UnitOption of(long id, String label) {
        var option = new UnitOption();
        option.id = id;
        option.label = label;
        return option;
    }

    /** Equal by value: the same units set again are no change, and do not go to the client again. */
    @Override
    public boolean equals(Object obj) {
        return obj instanceof UnitOption other && this.id == other.id && Objects.equals(this.label, other.label);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id, this.label);
    }
}

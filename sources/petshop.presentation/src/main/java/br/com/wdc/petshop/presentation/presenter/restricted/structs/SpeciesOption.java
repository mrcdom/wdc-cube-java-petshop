package br.com.wdc.petshop.presentation.presenter.restricted.structs;

import java.io.Serializable;
import java.util.Objects;

import br.com.wdc.petshop.api.pet.SpeciesQuery.SpeciesRow;

/** A species of a picker: its id and its name, in the page's language (pet shop D62: the species are data). */
public class SpeciesOption implements Serializable {

    private static final long serialVersionUID = 7316420581193827465L;

    public String id;

    public String name;

    public static SpeciesOption of(SpeciesRow species) {
        var option = new SpeciesOption();
        option.id = species.id();
        option.name = species.name();
        return option;
    }

    /** Equal by value: the same species set again are no change, and do not go to the client again. */
    @Override
    public boolean equals(Object obj) {
        return obj instanceof SpeciesOption other && Objects.equals(this.id, other.id) && Objects.equals(this.name,
                other.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id, this.name);
    }
}

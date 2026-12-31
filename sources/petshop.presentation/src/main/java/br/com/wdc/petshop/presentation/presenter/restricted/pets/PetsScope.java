package br.com.wdc.petshop.presentation.presenter.restricted.pets;

import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;

/**
 * The section's state, which no view draws (no {@code CLASS_ID}): in props, so a failed navigation gives it back
 * (framework ADR 0037). The list draws it.
 */
public class PetsScope extends Scope {

    public final Prop<String> search = prop("search");

    public final Prop<String> species = prop("species");

    public final Prop<AnimalSize> size = prop("size");

    public final Prop<Integer> page = prop("page", 1);

    public final Prop<PetLayout> view = prop("view", PetLayout.CARDS);
}

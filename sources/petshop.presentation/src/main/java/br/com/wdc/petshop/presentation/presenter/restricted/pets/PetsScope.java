package br.com.wdc.petshop.presentation.presenter.restricted.pets;

import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;

/**
 * The section's state, which no view draws (no {@code CLASS_ID}): in props, so a failed navigation gives it back
 * (framework ADR 0037). The list draws it.
 */
public class PetsScope extends Scope {

    public final Prop<String> search = prop();

    public final Prop<String> species = prop();

    public final Prop<AnimalSize> size = prop();

    public final Prop<Integer> page = prop(1);

    public final Prop<String> view = prop(PetsKeys.VIEWS.get(0));
}

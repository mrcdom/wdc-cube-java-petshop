package br.com.wdc.petshop.api.impl.pet;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.pet.PetGet;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.domain.pet.PetRepository;

/** A pet's row, for any member of the staff. */
public final class PetGetImpl implements ApiImpl<PetGet, PetRow> {

    @Override
    public PetRow run(PetGet action, ApiContext context) {
        context.requireUser();
        return PetRows.find(PetRepository.BEAN.get()
                .with(PetshopAmbients.of(context)), action.petId());
    }
}

package br.com.wdc.petshop.api.impl.pet;

import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.pet.PetStructs.VaccineRow;
import br.com.wdc.petshop.api.pet.VaccineQuery;

/** A pet's vaccines, the most recent first, for any member of the staff. */
public final class VaccineQueryImpl implements ApiImpl<VaccineQuery, List<VaccineRow>> {

    @Override
    public List<VaccineRow> run(VaccineQuery action, ApiContext context) {
        context.requireUser();
        var ambient = PetshopAmbients.of(context);
        var petId = new AuxPetLookup(ambient).require(action.petId());
        return new AuxVaccineLookup(ambient).rowsOf(petId);
    }
}

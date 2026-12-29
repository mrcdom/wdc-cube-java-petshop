package br.com.wdc.petshop.api.impl.pet;

import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.pet.PetStructs.VaccineRow;
import br.com.wdc.petshop.api.pet.VaccineQuery;

/** A pet's vaccines, the most recent first, for any member of the staff. */
public final class VaccineQueryImpl implements ApiCall<VaccineQuery, List<VaccineRow>> {

    private final ApiContext context;

    private final Repos repos;

    VaccineQueryImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public List<VaccineRow> run(VaccineQuery action) {
        this.context.requireUser();
        var petId = new AuxPetLookup(this.repos).require(action.petId());
        return new AuxVaccineLookup(this.repos).rowsOf(petId);
    }
}

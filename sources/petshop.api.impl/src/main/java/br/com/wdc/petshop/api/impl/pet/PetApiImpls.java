package br.com.wdc.petshop.api.impl.pet;

import br.com.wdc.framework.api.server.ApiRegistry;
import br.com.wdc.petshop.api.pet.BreedQuery;
import br.com.wdc.petshop.api.pet.MedicalNoteCreate;
import br.com.wdc.petshop.api.pet.MedicalNoteQuery;
import br.com.wdc.petshop.api.pet.PedigreeGet;
import br.com.wdc.petshop.api.pet.PetCreate;
import br.com.wdc.petshop.api.pet.PetDelete;
import br.com.wdc.petshop.api.pet.PetFacetsGet;
import br.com.wdc.petshop.api.pet.PetGet;
import br.com.wdc.petshop.api.pet.PetImageGet;
import br.com.wdc.petshop.api.pet.PetPhotoCreate;
import br.com.wdc.petshop.api.pet.PetQuery;
import br.com.wdc.petshop.api.pet.PetUpdate;
import br.com.wdc.petshop.api.pet.SpeciesQuery;
import br.com.wdc.petshop.api.pet.VaccineQuery;
import br.com.wdc.petshop.api.pet.VaccineReplace;

/** The implementations of the subject {@code pet}. */
public final class PetApiImpls {

    private PetApiImpls() {
    }

    public static ApiRegistry register(ApiRegistry registry) {
        return registry.register(PetQuery.CONTRACT, new PetQueryImpl())
                .register(PetFacetsGet.CONTRACT, new PetFacetsGetImpl())
                .register(PetGet.CONTRACT, new PetGetImpl())
                .register(PetCreate.CONTRACT, new PetCreateImpl())
                .register(PetUpdate.CONTRACT, new PetUpdateImpl())
                .register(PetDelete.CONTRACT, new PetDeleteImpl())
                .register(PetPhotoCreate.CONTRACT, new PetPhotoCreateImpl())
                .register(PetImageGet.CONTRACT, new PetImageGetImpl())
                .register(SpeciesQuery.CONTRACT, new SpeciesQueryImpl())
                .register(BreedQuery.CONTRACT, new BreedQueryImpl())
                .register(VaccineQuery.CONTRACT, new VaccineQueryImpl())
                .register(VaccineReplace.CONTRACT, new VaccineReplaceImpl())
                .register(MedicalNoteQuery.CONTRACT, new MedicalNoteQueryImpl())
                .register(MedicalNoteCreate.CONTRACT, new MedicalNoteCreateImpl())
                .register(PedigreeGet.CONTRACT, new PedigreeGetImpl());
    }
}

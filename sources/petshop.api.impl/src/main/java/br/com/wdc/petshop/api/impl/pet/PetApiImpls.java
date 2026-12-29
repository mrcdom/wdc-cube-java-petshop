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
        return registry.register(PetQuery.CONTRACT, PetQueryImpl::new)
                .register(PetFacetsGet.CONTRACT, PetFacetsGetImpl::new)
                .register(PetGet.CONTRACT, PetGetImpl::new)
                .register(PetCreate.CONTRACT, PetCreateImpl::new)
                .register(PetUpdate.CONTRACT, PetUpdateImpl::new)
                .register(PetDelete.CONTRACT, PetDeleteImpl::new)
                .register(PetPhotoCreate.CONTRACT, PetPhotoCreateImpl::new)
                .register(PetImageGet.CONTRACT, PetImageGetImpl::new)
                .register(SpeciesQuery.CONTRACT, SpeciesQueryImpl::new)
                .register(BreedQuery.CONTRACT, BreedQueryImpl::new)
                .register(VaccineQuery.CONTRACT, VaccineQueryImpl::new)
                .register(VaccineReplace.CONTRACT, VaccineReplaceImpl::new)
                .register(MedicalNoteQuery.CONTRACT, MedicalNoteQueryImpl::new)
                .register(MedicalNoteCreate.CONTRACT, MedicalNoteCreateImpl::new)
                .register(PedigreeGet.CONTRACT, PedigreeGetImpl::new);
    }
}

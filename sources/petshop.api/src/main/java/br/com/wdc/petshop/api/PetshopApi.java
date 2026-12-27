package br.com.wdc.petshop.api;

import java.util.List;
import java.util.stream.Stream;

import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.session.SessionApi;
import br.com.wdc.petshop.api.account.PasswordRecover;
import br.com.wdc.petshop.api.catalog.ProductQuery;
import br.com.wdc.petshop.api.customer.CepGet;
import br.com.wdc.petshop.api.customer.CustomerCreate;
import br.com.wdc.petshop.api.customer.CustomerDelete;
import br.com.wdc.petshop.api.customer.CustomerFacetsGet;
import br.com.wdc.petshop.api.customer.CustomerGet;
import br.com.wdc.petshop.api.customer.CustomerHistoryGet;
import br.com.wdc.petshop.api.customer.CustomerPetQuery;
import br.com.wdc.petshop.api.customer.CustomerQuery;
import br.com.wdc.petshop.api.customer.CustomerUpdate;
import br.com.wdc.petshop.api.file.FileCreate;
import br.com.wdc.petshop.api.file.FileGet;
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
import br.com.wdc.petshop.api.profile.ProfileQuery;

/** Every action of the pet shop, then the session's (framework ADR 0105): what the server serves, exactly. */
public final class PetshopApi {

    public static final List<ActionContract<?, ?, ?>> ALL = Stream.concat(Stream.of(
            PasswordRecover.CONTRACT,
            ProfileQuery.CONTRACT,
            CepGet.CONTRACT,
            CustomerQuery.CONTRACT,
            CustomerFacetsGet.CONTRACT,
            CustomerGet.CONTRACT,
            CustomerCreate.CONTRACT,
            CustomerUpdate.CONTRACT,
            CustomerDelete.CONTRACT,
            CustomerHistoryGet.CONTRACT,
            CustomerPetQuery.CONTRACT,
            ProductQuery.CONTRACT,
            PetQuery.CONTRACT,
            PetFacetsGet.CONTRACT,
            PetGet.CONTRACT,
            PetCreate.CONTRACT,
            PetUpdate.CONTRACT,
            PetDelete.CONTRACT,
            PetPhotoCreate.CONTRACT,
            PetImageGet.CONTRACT,
            SpeciesQuery.CONTRACT,
            BreedQuery.CONTRACT,
            VaccineQuery.CONTRACT,
            VaccineReplace.CONTRACT,
            MedicalNoteQuery.CONTRACT,
            MedicalNoteCreate.CONTRACT,
            PedigreeGet.CONTRACT,
            FileCreate.CONTRACT,
            FileGet.CONTRACT), SessionApi.ALL.stream())
            .<ActionContract<?, ?, ?>>map(contract -> contract)
            .toList();

    private PetshopApi() {
    }
}

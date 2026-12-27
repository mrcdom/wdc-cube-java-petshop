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
            ProductQuery.CONTRACT), SessionApi.ALL.stream())
            .<ActionContract<?, ?, ?>>map(contract -> contract)
            .toList();

    private PetshopApi() {
    }
}

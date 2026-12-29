package br.com.wdc.petshop.api.impl.customer;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.customer.CepGet;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.domain.customer.CepDirectory;

/** The address of a CEP, from the chain's directory; a CEP outside its ranges is not found. */
public final class CepGetImpl implements ApiCall<CepGet, CepGet.CepAddress> {

    private final ApiContext context;

    CepGetImpl(ApiContext context) {
        this.context = context;
    }

    @Override
    public CepGet.CepAddress run(CepGet action) {
        this.context.requireUser();
        var found = CepDirectory.find(action.cep());
        if (found == null) {
            throw new ApiException(CustomerStructs.Error.CEP_NOT_FOUND);
        }
        return new CepGet.CepAddress(found.cep(), found.street(), found.district(), found.city(), found.state(), found
                .unitId());
    }
}

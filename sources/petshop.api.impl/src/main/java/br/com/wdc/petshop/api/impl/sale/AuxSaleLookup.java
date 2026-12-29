package br.com.wdc.petshop.api.impl.sale;

import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.domain.sale.Sale;
import br.com.wdc.petshop.domain.sale.SaleRepository;
import br.com.wdc.petshop.domain.unit.Unit;

/** Finds a sale of the caller's units, in the request's ambient; {@code SALE_NOT_FOUND} otherwise. */
final class AuxSaleLookup {

    private final ApiContext context;

    private final SaleRepository sales;

    AuxSaleLookup(ApiContext context) {
        this.context = context;
        this.sales = SaleRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
    }

    /** A sale of the caller's units, by the projection; {@code SALE_NOT_FOUND} otherwise. */
    Sale find(Long saleId, Sale projection) {
        var sale = saleId == null ? null
                : this.sales.fetchById(saleId, projection.withUnit(Objects.requireNonNullElseGet(projection.unit(),
                        () -> new Unit().withId(ProjectionValues.INSTANCE.i64))));
        if (sale == null || sale.unit() == null || !UserUnits.of(this.context)
                .contains(sale.unit()
                        .id())) {
            throw new ApiException(SaleStructs.Error.SALE_NOT_FOUND);
        }
        return sale;
    }
}

package br.com.wdc.petshop.api.impl.sale;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.sale.SaleCreate;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleDetail;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.sale.Sale;
import br.com.wdc.petshop.domain.sale.SaleRepository;
import br.com.wdc.petshop.domain.sale.SaleStatus;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.user.User;

/** Opens a draft at one of the caller's units, sold by the caller, now, with no items. */
public final class SaleCreateImpl implements ApiImpl<SaleCreate, SaleDetail> {

    @Override
    public SaleDetail run(SaleCreate action, ApiContext context) {
        var user = context.requireRole(SaleCreate.ROLES);
        var ambient = PetshopAmbients.of(context);
        var fields = action.sale();
        var unitId = fields == null ? null : fields.unitId();
        if (unitId == null || !UserUnits.of(context)
                .contains(unitId)) {
            throw new ApiException(SaleStructs.Error.UNIT_NOT_YOURS);
        }
        var customerId = new AuxSaleFieldsReader(ambient).customerOf(fields.customerId());
        var sales = SaleRepository.BEAN.get()
                .with(ambient);
        var sale = new Sale().withUnit(new Unit().withId(unitId))
                .withSeller(new User().withId(user.userId()))
                .withCustomer(customerId == null ? null : new Customer().withId(customerId))
                .withStatus(SaleStatus.DRAFT)
                .withItems(List.of())
                .withPayments(List.of())
                .withTotal(0)
                .withAt(LocalDateTime.now(context.clock())
                        .truncatedTo(ChronoUnit.SECONDS));
        sales.insert(sale);
        return AuxSaleRows.detailOf(sales.fetchById(sale.id(), AuxSaleRows.detailProjection(sales)));
    }
}

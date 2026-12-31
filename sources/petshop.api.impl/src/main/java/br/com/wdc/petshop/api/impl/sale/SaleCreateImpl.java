package br.com.wdc.petshop.api.impl.sale;

import java.time.LocalDateTime;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.domain.security.SecurityContext;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.sale.SaleCreate;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleDetail;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.sale.Sale;
import br.com.wdc.petshop.domain.sale.SaleStatus;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.user.User;

/** Opens a draft at one of the caller's units, sold by the caller, now, with no items. */
public final class SaleCreateImpl implements ApiCall<SaleCreate, SaleDetail> {

    private final ApiContext context;

    /** Who calls: checked before the transaction opens. */
    private final SecurityContext user;

    private final Repos repos;

    SaleCreateImpl(ApiContext context) {
        this.user = context.requireRole(SaleCreate.ROLES);
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public SaleDetail run(SaleCreate action) {
        var fields = action.sale();
        var unitId = fields == null ? null : fields.unitId();
        if (unitId == null || !UserUnits.of(this.context)
                .contains(unitId)) {
            throw new ApiException(SaleStructs.Error.UNIT_NOT_YOURS);
        }
        var customerId = new AuxSaleFieldsReader(this.repos).customerOf(fields.customerId());
        var sales = this.repos.sales();
        var sale = new Sale()
                .withUnit(new Unit().withId(unitId))
                .withSeller(new User().withId(this.user.userId()))
                .withCustomer(customerId == null ? null : new Customer().withId(customerId))
                .withStatus(SaleStatus.DRAFT)
                .withItems(List.of())
                .withPayments(List.of())
                .withTotal(0)
                .withAt(LocalDateTime.now(this.context.clock()));
        sales.insert(sale);
        return AuxSaleRows.detailOf(sales.fetchById(sale.id(), AuxSaleRows.detailProjection(sales)));
    }
}

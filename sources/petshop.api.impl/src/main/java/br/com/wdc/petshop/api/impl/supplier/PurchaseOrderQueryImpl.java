package br.com.wdc.petshop.api.impl.supplier;

import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.supplier.PurchaseOrderQuery;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderRow;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderCriteria;

/** A supplier's purchase orders, the most recent first, for any member of the staff. */
public final class PurchaseOrderQueryImpl implements ApiCall<PurchaseOrderQuery, List<OrderRow>> {

    private final ApiContext context;

    private final Repos repos;

    PurchaseOrderQueryImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public List<OrderRow> run(PurchaseOrderQuery action) {
        this.context.requireUser();
        var supplierId = new AuxSupplierLookup(this.repos).require(action.supplierId());
        return this.repos.purchaseOrders()
                .fetch(new PurchaseOrderCriteria()
                        .withSupplierId(supplierId)
                        .withOrderBy(PurchaseOrderCriteria.OrderBy.MOST_RECENT_FIRST)
                        .withProjection(AuxPurchaseOrderRows.projection()), 0, AuxPurchaseOrderRows.MOST)
                .stream()
                .map(AuxPurchaseOrderRows::rowOf)
                .toList();
    }
}

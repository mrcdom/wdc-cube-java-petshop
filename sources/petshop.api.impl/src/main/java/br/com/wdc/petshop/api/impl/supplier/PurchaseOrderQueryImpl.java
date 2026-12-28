package br.com.wdc.petshop.api.impl.supplier;

import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.supplier.PurchaseOrderQuery;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderRow;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderCriteria;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderRepository;

/** A supplier's purchase orders, the most recent first, for any member of the staff. */
public final class PurchaseOrderQueryImpl implements ApiImpl<PurchaseOrderQuery, List<OrderRow>> {

    @Override
    public List<OrderRow> run(PurchaseOrderQuery action, ApiContext context) {
        context.requireUser();
        var ambient = PetshopAmbients.of(context);
        var supplierId = new AuxSupplierLookup(ambient).require(action.supplierId());
        return PurchaseOrderRepository.BEAN.get()
                .with(ambient)
                .fetch(new PurchaseOrderCriteria().withSupplierId(supplierId)
                        .withOrderBy(PurchaseOrderCriteria.OrderBy.MOST_RECENT_FIRST)
                        .withProjection(AuxPurchaseOrderRows.projection()), 0, AuxPurchaseOrderRows.MOST)
                .stream()
                .map(AuxPurchaseOrderRows::rowOf)
                .toList();
    }
}

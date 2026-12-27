package br.com.wdc.petshop.api.impl.supplier;

import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.supplier.PurchaseOrderQuery;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderRow;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderCriteria;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderRepository;
import br.com.wdc.petshop.domain.supplier.SupplierRepository;

/** A supplier's purchase orders, the most recent first, for any member of the staff. */
public final class PurchaseOrderQueryImpl implements ApiImpl<PurchaseOrderQuery, List<OrderRow>> {

    @Override
    public List<OrderRow> run(PurchaseOrderQuery action, ApiContext context) {
        context.requireUser();
        var ambient = PetshopAmbients.of(context);
        var supplierId = SupplierRows.require(SupplierRepository.BEAN.get()
                .with(ambient), action.supplierId());
        return PurchaseOrderRepository.BEAN.get()
                .with(ambient)
                .fetch(new PurchaseOrderCriteria().withSupplierId(supplierId)
                        .withOrderBy(PurchaseOrderCriteria.OrderBy.MOST_RECENT_FIRST)
                        .withProjection(PurchaseOrders.projection()), 0, PurchaseOrders.MOST)
                .stream()
                .map(PurchaseOrders::rowOf)
                .toList();
    }
}

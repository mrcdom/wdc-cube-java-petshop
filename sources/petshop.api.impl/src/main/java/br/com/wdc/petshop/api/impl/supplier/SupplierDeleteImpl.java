package br.com.wdc.petshop.api.impl.supplier;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.supplier.SupplierDelete;
import br.com.wdc.petshop.api.supplier.SupplierStructs;
import br.com.wdc.petshop.domain.product.ProductCriteria;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderCriteria;
import br.com.wdc.petshop.domain.supplier.SupplierCriteria;

/** Deletes a supplier with no products and no purchase orders. */
public final class SupplierDeleteImpl implements ApiCall<SupplierDelete, Void> {

    private final ApiContext context;

    private final Repos repos;

    SupplierDeleteImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public Void run(SupplierDelete action) {
        this.context.requireRole(SupplierDelete.ROLES);
        var suppliers = this.repos.suppliers();
        var supplierId = new AuxSupplierLookup(this.repos).require(action.supplierId());
        var products = this.repos.products()
                .count(new ProductCriteria().withSupplierId(supplierId));
        var orders = this.repos.purchaseOrders()
                .count(new PurchaseOrderCriteria().withSupplierId(supplierId));
        if (products > 0 || orders > 0) {
            throw new ApiException(SupplierStructs.Error.SUPPLIER_IN_USE);
        }
        suppliers.delete(new SupplierCriteria().withSupplierId(supplierId));
        return null;
    }
}

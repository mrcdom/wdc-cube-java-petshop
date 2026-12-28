package br.com.wdc.petshop.api.impl.catalog;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductRow;
import br.com.wdc.petshop.api.catalog.ProductUpdate;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.catalog.Products.Fields;
import br.com.wdc.petshop.domain.product.ProductRepository;

/** Changes a product's registration: every field checked, the name in the request's language. */
public final class ProductUpdateImpl implements ApiImpl<ProductUpdate, ProductRow> {

    @Override
    public ProductRow run(ProductUpdate action, ApiContext context) {
        context.requireRole(ProductUpdate.ROLES);
        var ambient = PetshopAmbients.of(context);
        var categories = Categories.read(ambient);
        var current = Products.find(ProductRepository.BEAN.get()
                .with(ambient), action.productId());
        var fields = action.fields() == null ? new Fields(null, null, null, null, null, null, null, null)
                : Fields.of(action.fields());
        Products.update(current, Products.read(fields, current.id(), ambient, categories), ambient);
        return Products.rowOf(current.id(), ambient, categories);
    }
}

package br.com.wdc.petshop.api.impl.catalog;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductRow;
import br.com.wdc.petshop.api.catalog.ProductUpdate;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.catalog.AuxProductFieldsReader.Fields;

/** Changes a product's registration: every field checked, the name in the request's language. */
public final class ProductUpdateImpl implements ApiCall<ProductUpdate, ProductRow> {

    private final ApiContext context;

    private final Repos repos;

    ProductUpdateImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public ProductRow run(ProductUpdate action) {
        this.context.requireRole(ProductUpdate.ROLES);
        var categories = AuxCategoryTree.read(this.repos);
        var lookup = new AuxProductLookup(this.repos);
        var current = lookup.find(action.productId());
        var fields = action.fields() == null ? new Fields(null, null, null, null, null, null, null, null)
                : Fields.of(action.fields());
        new AuxProductRegistration(this.repos).update(current,
                new AuxProductFieldsReader(this.repos).read(fields, current.id(),
                        categories));
        return lookup.row(current.id(), categories);
    }
}

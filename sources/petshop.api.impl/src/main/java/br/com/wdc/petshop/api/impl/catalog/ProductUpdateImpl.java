package br.com.wdc.petshop.api.impl.catalog;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductRow;
import br.com.wdc.petshop.api.catalog.ProductUpdate;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.catalog.AuxProductFieldsReader.Fields;

/** Changes a product's registration: every field checked, the name in the request's language. */
public final class ProductUpdateImpl implements ApiImpl<ProductUpdate, ProductRow> {

    @Override
    public ProductRow run(ProductUpdate action, ApiContext context) {
        context.requireRole(ProductUpdate.ROLES);
        var repos = Repos.of(context);
        var categories = AuxCategoryTree.read(repos);
        var lookup = new AuxProductLookup(repos);
        var current = lookup.find(action.productId());
        var fields = action.fields() == null ? new Fields(null, null, null, null, null, null, null, null)
                : Fields.of(action.fields());
        new AuxProductRegistration(repos).update(current,
                new AuxProductFieldsReader(repos).read(fields, current.id(),
                        categories));
        return lookup.row(current.id(), categories);
    }
}

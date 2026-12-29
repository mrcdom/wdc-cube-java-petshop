package br.com.wdc.petshop.api.impl.catalog;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductRow;
import br.com.wdc.petshop.api.catalog.ProductCreate;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.catalog.AuxProductFieldsReader.Fields;

/** Registers a product: its fields checked, a new SKU, no stock at every unit. */
public final class ProductCreateImpl implements ApiCall<ProductCreate, ProductRow> {

    private final ApiContext context;

    private final Repos repos;

    ProductCreateImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public ProductRow run(ProductCreate action) {
        this.context.requireRole(ProductCreate.ROLES);
        var categories = AuxCategoryTree.read(this.repos);
        var fields = action.fields() == null ? new Fields(null, null, null, null, null, null, null, null)
                : Fields.of(action.fields());
        var id = new AuxProductRegistration(this.repos).insert(new AuxProductFieldsReader(this.repos).read(fields, null,
                categories));
        return new AuxProductLookup(this.repos).row(id, categories);
    }
}

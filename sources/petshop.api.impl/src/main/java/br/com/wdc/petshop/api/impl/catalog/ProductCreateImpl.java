package br.com.wdc.petshop.api.impl.catalog;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductRow;
import br.com.wdc.petshop.api.catalog.ProductCreate;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.catalog.AuxProductFieldsReader.Fields;

/** Registers a product: its fields checked, a new SKU, no stock at every unit. */
public final class ProductCreateImpl implements ApiImpl<ProductCreate, ProductRow> {

    @Override
    public ProductRow run(ProductCreate action, ApiContext context) {
        context.requireRole(ProductCreate.ROLES);
        var ambient = PetshopAmbients.of(context);
        var categories = AuxCategoryTree.read(ambient);
        var fields = action.fields() == null ? new Fields(null, null, null, null, null, null, null, null)
                : Fields.of(action.fields());
        var id = new AuxProductRegistration(ambient).insert(new AuxProductFieldsReader(ambient).read(fields, null,
                categories));
        return new AuxProductLookup(ambient).row(id, categories);
    }
}

package br.com.wdc.petshop.api.impl.catalog;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductRow;
import br.com.wdc.petshop.api.catalog.ProductCreate;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.catalog.Products.Fields;

/** Registers a product: its fields checked, a new SKU, no stock at every unit. */
public final class ProductCreateImpl implements ApiImpl<ProductCreate, ProductRow> {

    @Override
    public ProductRow run(ProductCreate action, ApiContext context) {
        context.requireRole(ProductCreate.ROLES);
        var ambient = PetshopAmbients.of(context);
        var categories = Categories.read(ambient);
        var fields = action.fields() == null ? new Fields(null, null, null, null, null, null, null, null)
                : Fields.of(action.fields());
        var id = Products.insert(Products.read(fields, null, ambient, categories), ambient);
        return Products.rowOf(id, ambient, categories);
    }
}

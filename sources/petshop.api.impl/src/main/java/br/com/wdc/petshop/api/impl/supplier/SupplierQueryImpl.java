package br.com.wdc.petshop.api.impl.supplier;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.Pages;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.supplier.SupplierQuery;
import br.com.wdc.petshop.api.supplier.SupplierQuery.SupplierPage;
import br.com.wdc.petshop.domain.supplier.SupplierCriteria;
import br.com.wdc.petshop.domain.supplier.SupplierRepository;

/** A page of suppliers, for any member of the staff. */
public final class SupplierQueryImpl implements ApiImpl<SupplierQuery, SupplierPage> {

    @Override
    public SupplierPage run(SupplierQuery action, ApiContext context) {
        context.requireUser();
        var suppliers = SupplierRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var criteria = new SupplierCriteria().withSearch(action.search())
                .withOrderBy(SupplierRows.orderOf(action.sort()));
        var total = suppliers.count(criteria);
        var pages = Pages.of(action.page(), action.size(), SupplierQuery.DEFAULT_SIZE, total);
        var rows = suppliers.fetch(criteria.withProjection(SupplierRows.projection()), pages.offset(), pages.size())
                .stream()
                .map(SupplierRows::rowOf)
                .toList();
        return new SupplierPage(rows, pages.page(), pages.totalPages(), total);
    }
}

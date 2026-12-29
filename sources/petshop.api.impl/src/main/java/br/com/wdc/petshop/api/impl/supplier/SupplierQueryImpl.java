package br.com.wdc.petshop.api.impl.supplier;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.supplier.SupplierQuery;
import br.com.wdc.petshop.api.supplier.SupplierQuery.SupplierPage;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierSort;
import br.com.wdc.petshop.domain.supplier.SupplierCriteria;

/** A page of suppliers, for any member of the staff. */
public final class SupplierQueryImpl implements ApiCall<SupplierQuery, SupplierPage> {

    /** The most terms an order takes. */

    private final ApiContext context;

    private final Repos repos;

    SupplierQueryImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public SupplierPage run(SupplierQuery action) {
        this.context.requireUser();
        var suppliers = this.repos.suppliers();
        var criteria = new SupplierCriteria()
                .withSearch(action.search())
                .withOrderBy(orderOf(action.sort()));
        // past the last page, the last
        var asked = Objects.requireNonNullElse(action.page(), 0);
        var size = Objects.requireNonNullElse(action.size(), SupplierQuery.DEFAULT_SIZE);
        var page = suppliers.fetchPage(criteria.withProjection(AuxSupplierRows.projection()), asked, size);
        var rows = page.items()
                .stream()
                .map(AuxSupplierRows::rowOf)
                .toList();
        return new SupplierPage(rows, page.page(), page.totalPages(), page.totalItems());
    }

    /** The order asked, by name when none: the contract refused a term that does not read. */
    private static List<SortTerm<SupplierCriteria.Field>> orderOf(List<SortTerm<SupplierSort>> sort) {
        var order = SortTerm.as(sort, SupplierCriteria.Field.class);
        return order.isEmpty() ? List.of(SortTerm.asc(SupplierCriteria.Field.NAME)) : order;
    }
}

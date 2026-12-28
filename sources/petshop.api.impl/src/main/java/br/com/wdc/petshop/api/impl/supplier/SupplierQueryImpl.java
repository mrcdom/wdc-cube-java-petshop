package br.com.wdc.petshop.api.impl.supplier;

import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.api.impl.Pages;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.supplier.SupplierQuery;
import br.com.wdc.petshop.api.supplier.SupplierQuery.SupplierPage;
import br.com.wdc.petshop.domain.SortTerm;
import br.com.wdc.petshop.domain.supplier.SupplierCriteria;
import br.com.wdc.petshop.domain.supplier.SupplierRepository;

/** A page of suppliers, for any member of the staff. */
public final class SupplierQueryImpl implements ApiImpl<SupplierQuery, SupplierPage> {

    /** The most terms an order takes. */
    private static final int MAX_SORT_TERMS = 4;

    @Override
    public SupplierPage run(SupplierQuery action, ApiContext context) {
        context.requireUser();
        var suppliers = SupplierRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var criteria = new SupplierCriteria().withSearch(action.search())
                .withOrderBy(orderOf(action.sort()));
        var total = suppliers.count(criteria);
        var pages = Pages.of(action.page(), action.size(), SupplierQuery.DEFAULT_SIZE, total);
        var rows = suppliers.fetch(criteria.withProjection(AuxSupplierRows.projection()), pages.offset(), pages.size())
                .stream()
                .map(AuxSupplierRows::rowOf)
                .toList();
        return new SupplierPage(rows, pages.page(), pages.totalPages(), total);
    }

    /** The order of the request; by name when none. An unknown field is an invalid input. */
    private static List<SortTerm<SupplierCriteria.Field>> orderOf(List<String> sort) {
        var terms = new ArrayList<SortTerm<SupplierCriteria.Field>>();
        for (var term : sort == null ? List.<String>of() : sort) {
            var parts = term.split(":", -1);
            var direction = parts.length > 1 ? parts[1] : "asc";
            if (!SupplierQuery.SORT_FIELDS.contains(parts[0]) || !(direction.equals("asc") || direction.equals(
                    "desc"))) {
                throw new InvalidRequestException("sort: field:asc or field:desc, the field one of "
                        + SupplierQuery.SORT_FIELDS);
            }
            var field = switch (parts[0]) {
            case "id" -> SupplierCriteria.Field.ID;
            case "cnpj" -> SupplierCriteria.Field.CNPJ;
            case "leadDays" -> SupplierCriteria.Field.LEAD_DAYS;
            case "productCount" -> SupplierCriteria.Field.PRODUCT_COUNT;
            case "openOrders" -> SupplierCriteria.Field.OPEN_ORDERS;
            default -> SupplierCriteria.Field.NAME;
            };
            terms.add(direction.equals("desc") ? SortTerm.desc(field) : SortTerm.asc(field));
        }
        if (terms.size() > MAX_SORT_TERMS) {
            throw new InvalidRequestException("sort: at most " + MAX_SORT_TERMS + " terms");
        }
        return terms.isEmpty() ? List.of(SortTerm.asc(SupplierCriteria.Field.NAME)) : terms;
    }
}

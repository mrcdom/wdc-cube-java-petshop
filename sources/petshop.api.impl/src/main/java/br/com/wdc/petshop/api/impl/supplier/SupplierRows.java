package br.com.wdc.petshop.api.impl.supplier;

import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.supplier.SupplierQuery;
import br.com.wdc.petshop.api.supplier.SupplierStructs;
import br.com.wdc.petshop.api.supplier.SupplierStructs.Contact;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierRow;
import br.com.wdc.petshop.domain.SortTerm;
import br.com.wdc.petshop.domain.supplier.Supplier;
import br.com.wdc.petshop.domain.supplier.SupplierContact;
import br.com.wdc.petshop.domain.supplier.SupplierCriteria;
import br.com.wdc.petshop.domain.supplier.SupplierRepository;

/** The supplier's row, as the actions of the subject {@code supplier} answer it, and the list's order. */
final class SupplierRows {

    /** The most terms an order takes. */
    static final int MAX_SORT_TERMS = 4;

    private SupplierRows() {
    }

    static Supplier projection() {
        var pv = ProjectionValues.INSTANCE;
        return new Supplier().withId(pv.i64)
                .withName(pv.str)
                .withCnpj(pv.str)
                .withLeadDays(pv.i32)
                .withContacts(pv.singletonList(new SupplierContact().withName(pv.str)
                        .withPhone(pv.str)
                        .withEmail(pv.str), null))
                .withProductCount(pv.i32)
                .withOpenOrderCount(pv.i32);
    }

    static SupplierRow rowOf(Supplier supplier) {
        var contacts = supplier.contacts() == null ? List.<SupplierContact>of() : supplier.contacts();
        return new SupplierRow(supplier.id(), text(supplier.name()), text(supplier.cnpj()), contacts.stream()
                .map(contact -> new Contact(text(contact.name()), text(contact.phone()), text(contact.email())))
                .toList(), supplier.leadDays(), supplier.productCount(), supplier.openOrderCount());
    }

    /** The supplier's row; {@code SUPPLIER_NOT_FOUND} when there is no such supplier. */
    static SupplierRow find(SupplierRepository suppliers, Long supplierId) {
        var supplier = supplierId == null ? null : suppliers.fetchById(supplierId, projection());
        if (supplier == null) {
            throw new ApiException(SupplierStructs.Error.SUPPLIER_NOT_FOUND);
        }
        return rowOf(supplier);
    }

    /** The supplier's key, when there is such a supplier; {@code SUPPLIER_NOT_FOUND} otherwise. */
    static long require(SupplierRepository suppliers, Long supplierId) {
        if (supplierId == null || suppliers.count(new SupplierCriteria().withSupplierId(supplierId)) == 0) {
            throw new ApiException(SupplierStructs.Error.SUPPLIER_NOT_FOUND);
        }
        return supplierId;
    }

    /** The order of the request; by name when none. An unknown field is an invalid input. */
    static List<SortTerm<SupplierCriteria.Field>> orderOf(List<String> sort) {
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

    static String text(String value) {
        return value == null ? "" : value;
    }
}

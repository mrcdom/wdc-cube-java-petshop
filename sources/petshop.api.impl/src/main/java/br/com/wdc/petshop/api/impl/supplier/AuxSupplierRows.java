package br.com.wdc.petshop.api.impl.supplier;

import java.util.List;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.supplier.SupplierStructs.Contact;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierRow;
import br.com.wdc.petshop.domain.supplier.Supplier;
import br.com.wdc.petshop.domain.supplier.SupplierContact;

/** A supplier mapped: the row's projection and its reading. */
final class AuxSupplierRows {

    private AuxSupplierRows() {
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

    static String text(String value) {
        return value == null ? "" : value;
    }
}

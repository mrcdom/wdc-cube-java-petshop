package br.com.wdc.petshop.api.impl.supplier;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.util.List;

import br.com.wdc.petshop.api.supplier.SupplierStructs.Contact;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierRow;
import br.com.wdc.petshop.domain.supplier.Supplier;
import br.com.wdc.petshop.domain.supplier.SupplierContact;

/** A supplier mapped: the row's projection and its reading. */
final class AuxSupplierRows {

    private AuxSupplierRows() {
    }

    static Supplier projection() {
        return new Supplier()
                .withId(PV.i64)
                .withName(PV.str)
                .withCnpj(PV.str)
                .withLeadDays(PV.i32)
                .withContacts(PV.singletonList(new SupplierContact()
                        .withName(PV.str)
                        .withPhone(PV.str)
                        .withEmail(PV.str), null))
                .withProductCount(PV.i32)
                .withOpenOrderCount(PV.i32);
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

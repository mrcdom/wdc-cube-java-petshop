package br.com.wdc.petshop.api.impl.supplier;

import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.supplier.SupplierStructs;
import br.com.wdc.petshop.api.supplier.SupplierStructs.Contact;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierFields;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.supplier.Supplier;
import br.com.wdc.petshop.domain.supplier.SupplierContact;
import br.com.wdc.petshop.domain.supplier.SupplierCriteria;
import br.com.wdc.petshop.domain.supplier.SupplierRepository;

/**
 * Reads what a registration writes into a supplier, as the TypeScript pet shop does: the name 1 to 80 letters, a valid
 * CNPJ no other supplier has, contacts with a name of 1 to 60 letters, a lead time of 0 to 120 days.
 */
final class AuxSupplierFieldsReader {

    private final SupplierRepository suppliers;

    AuxSupplierFieldsReader(PetshopAmbient ambient) {
        this.suppliers = SupplierRepository.BEAN.get()
                .with(ambient);
    }

    Supplier read(SupplierFields fields, Supplier into) {
        if (fields == null) {
            throw new ApiException(SupplierStructs.Error.INVALID_NAME);
        }
        var name = fields.name() == null ? ""
                : fields.name()
                        .strip();
        if (name.isEmpty() || name.length() > 80) {
            throw new ApiException(SupplierStructs.Error.INVALID_NAME);
        }
        var cnpj = digits(fields.cnpj());
        if (!validCnpj(cnpj)) {
            throw new ApiException(SupplierStructs.Error.CNPJ_INVALID);
        }
        var pv = ProjectionValues.INSTANCE;
        var same = this.suppliers.fetch(new SupplierCriteria().withCnpj(cnpj)
                .withProjection(new Supplier().withId(pv.i64)), 0, 10);
        if (same.stream()
                .anyMatch(other -> !other.id()
                        .equals(into.id()))) {
            throw new ApiException(SupplierStructs.Error.CNPJ_TAKEN);
        }
        var contacts = new ArrayList<SupplierContact>();
        for (var contact : fields.contacts() == null ? List.<Contact>of() : fields.contacts()) {
            var contactName = contact == null || contact.name() == null ? ""
                    : contact.name()
                            .strip();
            var email = contact == null || contact.email() == null ? ""
                    : contact.email()
                            .strip();
            if (contactName.isEmpty() || contactName.length() > 60 || email.length() > 120) {
                throw new ApiException(SupplierStructs.Error.INVALID_CONTACT);
            }
            contacts.add(new SupplierContact().withName(contactName)
                    .withPhone(digits(contact.phone()))
                    .withEmail(email));
        }
        var leadDays = fields.leadDays();
        if (leadDays == null || leadDays < 0 || leadDays > 120) {
            throw new ApiException(SupplierStructs.Error.INVALID_LEAD_DAYS);
        }
        return into.withName(name)
                .withCnpj(cnpj)
                .withContacts(List.copyOf(contacts))
                .withLeadDays(leadDays);
    }

    private static String digits(String text) {
        return text == null ? "" : text.replaceAll("\\D", "");
    }

    /** A CNPJ with its two check digits right: 14 digits, not all the same. */
    static boolean validCnpj(String cnpj) {
        if (cnpj.length() != 14 || cnpj.matches("(\\d)\\1{13}")) {
            return false;
        }
        int[] weights = { 6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2 };
        for (var length = 12; length <= 13; length++) {
            var sum = 0;
            for (var i = 0; i < length; i++) {
                sum += (cnpj.charAt(i) - '0') * weights[weights.length - length + i];
            }
            var rest = sum % 11;
            var digit = rest < 2 ? 0 : 11 - rest;
            if (digit != cnpj.charAt(length) - '0') {
                return false;
            }
        }
        return true;
    }
}

package br.com.wdc.petshop.api.impl.supplier;

import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.BrDocuments;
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
 * CNPJ (numeric or alphanumeric) no other supplier has, contacts with a name of 1 to 60 letters and an e-mail, when
 * there is one, in its form, a lead time of 0 to 120 days.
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
        var cnpj = cnpjOf(fields, into);
        var contacts = new ArrayList<SupplierContact>();
        for (var contact : fields.contacts() == null ? List.<Contact>of() : fields.contacts()) {
            contacts.add(contactOf(contact));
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

    /** The CNPJ, its digits: valid, and no other supplier's. */
    private String cnpjOf(SupplierFields fields, Supplier into) {
        var cnpj = BrDocuments.cnpjOf(fields.cnpj());
        if (!BrDocuments.validCnpj(cnpj)) {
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
        return cnpj;
    }

    /** A contact: a name of up to 60 letters, a phone, an e-mail (valid, when given). */
    private static SupplierContact contactOf(Contact contact) {
        var contactName = contact == null || contact.name() == null ? ""
                : contact.name()
                        .strip();
        var email = contact == null || contact.email() == null ? ""
                : contact.email()
                        .strip();
        if (contactName.isEmpty() || contactName.length() > 60 || email.length() > 120 || !email.isEmpty()
                && !BrDocuments.validEmail(email)) {
            throw new ApiException(SupplierStructs.Error.INVALID_CONTACT);
        }
        return new SupplierContact().withName(contactName)
                .withPhone(BrDocuments.phoneOf(contact.phone()))
                .withEmail(email);
    }
}

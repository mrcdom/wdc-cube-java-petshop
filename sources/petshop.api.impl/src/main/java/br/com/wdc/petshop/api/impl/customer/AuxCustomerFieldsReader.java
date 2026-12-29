package br.com.wdc.petshop.api.impl.customer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.BrDocuments;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerFields;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.customer.CustomerPhone;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitCriteria;
import br.com.wdc.petshop.domain.unit.UnitRepository;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.user.UserRepository;

/**
 * Reads what a registration writes into a customer, checking each field as the TypeScript pet shop does: the name 3 to
 * 80 letters, a valid CPF no other customer has, at least one phone of 10 or 11 digits, an e-mail in its form, a CEP
 * of 8 digits, a referrer that exists (not the customer), a unit that exists.
 */
final class AuxCustomerFieldsReader {

    private final ApiContext context;

    private final CustomerRepository customers;

    AuxCustomerFieldsReader(ApiContext context) {
        this.context = context;
        this.customers = CustomerRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
    }

    /**
     * The customer the fields describe, onto {@code into} (its key, when changing one); the unit, when the fields give
     * none, is {@code currentUnit} or else the caller's first.
     */
    Customer read(CustomerFields fields, Customer into, Long currentUnit) {
        if (fields == null) {
            throw new ApiException(CustomerStructs.Error.INVALID_NAME);
        }
        var name = trim(fields.name());
        if (name.length() < 3 || name.length() > 80) {
            throw new ApiException(CustomerStructs.Error.INVALID_NAME);
        }
        var cpf = cpfOf(fields, into);
        var phones = phonesOf(fields);
        var email = trim(fields.email());
        if (!email.isEmpty() && (email.length() > 120 || !BrDocuments.validEmail(email))) {
            throw new ApiException(CustomerStructs.Error.INVALID_EMAIL);
        }
        var cep = BrDocuments.digits(fields.cep());
        if (!cep.isEmpty() && !BrDocuments.validCep(cep)) {
            throw new ApiException(CustomerStructs.Error.INVALID_CEP);
        }
        var address = trim(fields.address());
        if (address.length() > 200) {
            address = address.substring(0, 200);
        }
        var referredBy = referredByOf(fields, into);
        var unitId = unitIdOf(fields, currentUnit);
        return into.withName(name)
                .withCpf(cpf)
                .withPhones(List.copyOf(phones))
                .withEmail(email)
                .withCep(cep)
                .withAddress(address)
                .withReferredBy(referredBy == null ? null : new Customer().withId(referredBy))
                .withMarketing(Boolean.TRUE.equals(fields.marketing()))
                .withUnit(new Unit().withId(unitId));
    }

    /** The CPF, its digits: valid, and no other customer's. */
    private String cpfOf(CustomerFields fields, Customer into) {
        var cpf = BrDocuments.digits(fields.cpf());
        if (!BrDocuments.validCpf(cpf)) {
            throw new ApiException(CustomerStructs.Error.INVALID_CPF);
        }
        var others = new CustomerCriteria().withCpf(cpf);
        if (into.id() != null) {
            others.customerId()
                    .ne(into.id());
        }
        if (this.customers.count(others) > 0) {
            throw new ApiException(CustomerStructs.Error.CPF_TAKEN);
        }
        return cpf;
    }

    /** The phones, each valid; one at least. */
    private static List<CustomerPhone> phonesOf(CustomerFields fields) {
        var phones = new ArrayList<CustomerPhone>();
        for (var phone : fields.phones() == null ? List.<String>of() : fields.phones()) {
            var number = BrDocuments.phoneOf(phone);
            if (!BrDocuments.validPhone(number)) {
                throw new ApiException(CustomerStructs.Error.INVALID_PHONE, Map.of("phone", phone == null ? ""
                        : phone));
            }
            phones.add(new CustomerPhone().withPhone(number));
        }
        if (phones.isEmpty()) {
            throw new ApiException(CustomerStructs.Error.PHONE_REQUIRED);
        }
        return phones;
    }

    /** Who referred the customer: another customer there is; {@code null} for none. */
    private Long referredByOf(CustomerFields fields, Customer into) {
        var referredBy = fields.referredBy();
        if (referredBy != null && (Objects.equals(referredBy, into.id()) || this.customers.count(new CustomerCriteria()
                .withCustomerId(referredBy)) == 0)) {
            throw new ApiException(CustomerStructs.Error.REFERRER_MISSING);
        }
        return referredBy;
    }

    /** The unit asked for, else the customer's, else the caller's first: a unit there is. */
    private long unitIdOf(CustomerFields fields, Long currentUnit) {
        var unitId = Objects.requireNonNullElseGet(fields.unitId(), () -> currentUnit != null ? currentUnit
                : firstUnitOf(this.context));
        if (unitId == null || UnitRepository.BEAN.get()
                .fetchById(unitId, null) == null) {
            throw new ApiException(CustomerStructs.Error.UNIT_MISSING);
        }
        return unitId;
    }

    /** The first unit the caller works at. */
    private static Long firstUnitOf(ApiContext context) {
        var userId = context.requireUser()
                .userId();
        var pv = ProjectionValues.INSTANCE;
        var user = UserRepository.BEAN.get()
                .fetchById(userId, new User().withId(pv.i64)
                        .withUnits(pv.singletonList(new Unit().withId(pv.i64), new UnitCriteria())));
        return user == null || user.units() == null || user.units()
                .isEmpty() ? null
                        : user.units()
                                .get(0)
                                .id();
    }

    private static String trim(String text) {
        return text == null ? "" : text.trim();
    }
}

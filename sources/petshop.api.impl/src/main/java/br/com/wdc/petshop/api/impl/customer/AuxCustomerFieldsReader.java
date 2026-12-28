package br.com.wdc.petshop.api.impl.customer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.domain.projection.ProjectionValues;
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
        var cpf = digits(fields.cpf());
        if (!validCpf(cpf)) {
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
        var phones = new ArrayList<CustomerPhone>();
        for (var phone : fields.phones() == null ? List.<String>of() : fields.phones()) {
            var number = digits(phone);
            if (number.length() < 10 || number.length() > 11) {
                throw new ApiException(CustomerStructs.Error.INVALID_PHONE, Map.of("phone", phone == null ? ""
                        : phone));
            }
            phones.add(new CustomerPhone().withPhone(number));
        }
        if (phones.isEmpty()) {
            throw new ApiException(CustomerStructs.Error.PHONE_REQUIRED);
        }
        var email = trim(fields.email());
        if (!email.isEmpty() && (email.length() > 120 || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))) {
            throw new ApiException(CustomerStructs.Error.INVALID_EMAIL);
        }
        var cep = digits(fields.cep());
        if (!cep.isEmpty() && cep.length() != 8) {
            throw new ApiException(CustomerStructs.Error.INVALID_CEP);
        }
        var address = trim(fields.address());
        if (address.length() > 200) {
            address = address.substring(0, 200);
        }
        var referredBy = fields.referredBy();
        if (referredBy != null && (Objects.equals(referredBy, into.id()) || this.customers.count(new CustomerCriteria()
                .withCustomerId(referredBy)) == 0)) {
            throw new ApiException(CustomerStructs.Error.REFERRER_MISSING);
        }
        var unitId = fields.unitId() != null ? fields.unitId()
                : currentUnit != null ? currentUnit
                        : firstUnitOf(
                                this.context);
        if (unitId == null || UnitRepository.BEAN.get()
                .fetchById(unitId, null) == null) {
            throw new ApiException(CustomerStructs.Error.UNIT_MISSING);
        }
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

    private static String digits(String text) {
        return text == null ? "" : text.replaceAll("\\D", "");
    }

    /** A CPF with its two check digits right: 11 digits, not all the same. */
    static boolean validCpf(String cpf) {
        if (cpf.length() != 11 || cpf.matches("(\\d)\\1{10}")) {
            return false;
        }
        for (var length = 9; length <= 10; length++) {
            var sum = 0;
            for (var i = 0; i < length; i++) {
                sum += (cpf.charAt(i) - '0') * (length + 1 - i);
            }
            var rest = (sum * 10) % 11;
            if ((rest == 10 ? 0 : rest) != cpf.charAt(length) - '0') {
                return false;
            }
        }
        return true;
    }
}

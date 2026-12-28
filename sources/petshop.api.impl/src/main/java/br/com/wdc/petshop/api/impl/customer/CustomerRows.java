package br.com.wdc.petshop.api.impl.customer;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.customer.CustomerQuery;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.domain.SortTerm;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.customer.CustomerPhone;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.customer.CustomerSituation;
import br.com.wdc.petshop.domain.unit.Unit;

/**
 * What the subject {@code customer}'s implementations share: the row's projection and its reading, finding a customer
 * (or failing as not found), the list's filters and its order.
 */
public final class CustomerRows {

    /** How the actions write a moment: {@code YYYY-MM-DDTHH:MM}. */
    static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    /** The most terms an order takes. */
    static final int MAX_SORT_TERMS = 4;

    private CustomerRows() {
    }

    /** What a row reads of a customer. */
    public static Customer projection() {
        var pv = ProjectionValues.INSTANCE;
        return new Customer()
                .withId(pv.i64)
                .withName(pv.str)
                .withCpf(pv.str)
                .withPhones(pv.singletonList(new CustomerPhone().withPhone(pv.str), null))
                .withEmail(pv.str)
                .withCep(pv.str)
                .withAddress(pv.str)
                .withReferredBy(new Customer().withId(pv.i64))
                .withMarketing(pv.bool)
                .withBalance(pv.i32)
                .withCreatedAt(LocalDateTime.MIN)
                .withUnit(new Unit().withId(pv.i64)
                        .withName(pv.str))
                .withPetCount(pv.i32)
                .withSituation(CustomerSituation.ACTIVE);
    }

    public static CustomerRow rowOf(Customer customer) {
        return new CustomerRow(customer.id(), customer.name(), customer.cpf(), customer.phones() == null ? List.of()
                : customer.phones()
                        .stream()
                        .map(CustomerPhone::phone)
                        .toList(),
                customer.email(), customer.cep(), customer.address(), customer.referredBy() == null ? null
                        : customer.referredBy()
                                .id(),
                customer.marketing(), customer.balance(), customer.createdAt() == null ? null
                        : MINUTE.format(customer.createdAt()),
                customer.unit()
                        .id(),
                customer.unit()
                        .name(),
                customer.petCount(), customer.situation() == null ? null
                        : customer.situation()
                                .name());
    }

    /** The row of {@code customerId}; fails as not found when there is no such customer. */
    static CustomerRow find(CustomerRepository customers, Long customerId) {
        var customer = customers.fetchById(customerId, projection());
        if (customer == null) {
            throw new ApiException(CustomerStructs.Error.CUSTOMER_NOT_FOUND);
        }
        return rowOf(customer);
    }

    /** The situation of the request; {@code null} for none; an unknown one is an invalid input. */
    static CustomerSituation situationOf(String situation) {
        if (situation == null || situation.isBlank()) {
            return null;
        }
        try {
            return CustomerSituation.valueOf(situation.trim());
        } catch (IllegalArgumentException unknown) {
            throw new InvalidRequestException("situation: one of ACTIVE, INACTIVE or DEBTOR");
        }
    }

    /** The list's filters: the words, the situation today, the unit. */
    static CustomerCriteria filters(String search, CustomerSituation situation, Long unitId) {
        return new CustomerCriteria().withSearch(search)
                .withSituation(situation)
                .withUnitId(unitId);
    }

    /** The order of the request ({@code field:asc}, ...); by name when none. An unknown field is an invalid input. */
    static List<SortTerm<CustomerCriteria.Field>> orderOf(List<String> sort) {
        var terms = new ArrayList<SortTerm<CustomerCriteria.Field>>();
        for (var term : sort == null ? List.<String>of() : sort) {
            var parts = term.split(":", -1);
            var direction = parts.length > 1 ? parts[1] : "asc";
            if (!CustomerQuery.SORT_FIELDS.contains(parts[0]) || !(direction.equals("asc") || direction.equals(
                    "desc"))) {
                throw new InvalidRequestException("sort: field:asc or field:desc, the field one of "
                        + CustomerQuery.SORT_FIELDS);
            }
            var field = switch (parts[0]) {
            case "id" -> CustomerCriteria.Field.ID;
            case "cpf" -> CustomerCriteria.Field.CPF;
            case "createdAt" -> CustomerCriteria.Field.CREATED_AT;
            case "balance" -> CustomerCriteria.Field.BALANCE;
            case "petCount" -> CustomerCriteria.Field.PET_COUNT;
            case "unitName" -> CustomerCriteria.Field.UNIT_NAME;
            case "situation" -> CustomerCriteria.Field.SITUATION;
            default -> CustomerCriteria.Field.NAME;
            };
            terms.add(direction.equals("desc") ? SortTerm.desc(field) : SortTerm.asc(field));
        }
        if (terms.size() > MAX_SORT_TERMS) {
            throw new InvalidRequestException("sort: at most " + MAX_SORT_TERMS + " terms");
        }
        return terms.isEmpty() ? List.of(SortTerm.asc(CustomerCriteria.Field.NAME)) : terms;
    }
}

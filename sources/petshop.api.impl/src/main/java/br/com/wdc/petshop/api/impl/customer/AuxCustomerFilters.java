package br.com.wdc.petshop.api.impl.customer;

import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.api.customer.CustomerQuery;
import br.com.wdc.petshop.domain.SortTerm;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.customer.CustomerSituation;

/** The customers' list as the request asks it: the words, the situation today, the unit, and the order. */
final class AuxCustomerFilters {

    private AuxCustomerFilters() {
    }

    /** The most terms an order takes. */
    static final int MAX_SORT_TERMS = 4;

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

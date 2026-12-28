package br.com.wdc.petshop.api.impl.customer;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.customer.CustomerPhone;
import br.com.wdc.petshop.domain.customer.CustomerSituation;
import br.com.wdc.petshop.domain.unit.Unit;

/**
 * A customer mapped: the row's projection and its reading. Shared on purpose: a campaign's audience shows its sample in
 * these rows.
 */
public final class AuxCustomerRows {

    /** How the actions write a moment: {@code YYYY-MM-DDTHH:MM}. */
    static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private AuxCustomerRows() {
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
                customer.petCount(), Codes.as(CustomerStructs.CustomerSituation.class, customer.situation()));
    }

}

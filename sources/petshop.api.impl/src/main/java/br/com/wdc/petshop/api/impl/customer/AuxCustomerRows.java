package br.com.wdc.petshop.api.impl.customer;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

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
        return new Customer()
                .withId(PV.i64)
                .withName(PV.str)
                .withCpf(PV.str)
                .withPhones(PV.singletonList(new CustomerPhone().withPhone(PV.str), null))
                .withEmail(PV.str)
                .withCep(PV.str)
                .withAddress(PV.str)
                .withReferredBy(new Customer().withId(PV.i64))
                .withMarketing(PV.bool)
                .withBalance(PV.i32)
                .withCreatedAt(LocalDateTime.MIN)
                .withUnit(new Unit()
                        .withId(PV.i64)
                        .withName(PV.str))
                .withPetCount(PV.i32)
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

package br.com.wdc.petshop.domain;

import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.transaction.TransactionService;

/** The pet shop's transactions: bound to its database by the host that starts it (framework ADR 0009). */
public final class PetshopTransactions {

    public static final AtomicReference<TransactionService> BEAN = new AtomicReference<>();

    private PetshopTransactions() {
    }
}

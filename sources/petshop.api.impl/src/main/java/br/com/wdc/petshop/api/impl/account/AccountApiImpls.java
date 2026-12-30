package br.com.wdc.petshop.api.impl.account;

import br.com.wdc.framework.api.server.ApiRegistry;
import br.com.wdc.petshop.api.account.PasswordRecover;

/** The account's actions: the recovery of a password. */
public final class AccountApiImpls {

    private AccountApiImpls() {
    }

    public static ApiRegistry register(ApiRegistry registry) {
        return registry.register(PasswordRecover.CONTRACT, _ -> new PasswordRecoverImpl());
    }
}

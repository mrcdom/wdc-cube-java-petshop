package br.com.wdc.petshop.api.impl.user;

import br.com.wdc.framework.api.server.ApiRegistry;
import br.com.wdc.petshop.api.user.UserQuery;

/** The implementations of the subject {@code user}. */
public final class UserApiImpls {

    private UserApiImpls() {
    }

    public static ApiRegistry register(ApiRegistry registry) {
        return registry.register(UserQuery.CONTRACT, new UserQueryImpl());
    }
}

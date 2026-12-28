package br.com.wdc.petshop.api.impl.user;

import br.com.wdc.framework.api.server.ApiRegistry;
import br.com.wdc.petshop.api.user.UserCreate;
import br.com.wdc.petshop.api.user.UserDelete;
import br.com.wdc.petshop.api.user.UserGet;
import br.com.wdc.petshop.api.user.UserQuery;
import br.com.wdc.petshop.api.user.UserUpdate;

/** The implementations of the subject {@code user}. */
public final class UserApiImpls {

    private UserApiImpls() {
    }

    public static ApiRegistry register(ApiRegistry registry) {
        return registry.register(UserQuery.CONTRACT, new UserQueryImpl())
                .register(UserGet.CONTRACT, new UserGetImpl())
                .register(UserCreate.CONTRACT, new UserCreateImpl())
                .register(UserUpdate.CONTRACT, new UserUpdateImpl())
                .register(UserDelete.CONTRACT, new UserDeleteImpl());
    }
}

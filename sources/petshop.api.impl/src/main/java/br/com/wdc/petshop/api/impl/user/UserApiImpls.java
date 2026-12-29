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
        return registry.register(UserQuery.CONTRACT, UserQueryImpl::new)
                .register(UserGet.CONTRACT, UserGetImpl::new)
                .register(UserCreate.CONTRACT, UserCreateImpl::new)
                .register(UserUpdate.CONTRACT, UserUpdateImpl::new)
                .register(UserDelete.CONTRACT, UserDeleteImpl::new);
    }
}

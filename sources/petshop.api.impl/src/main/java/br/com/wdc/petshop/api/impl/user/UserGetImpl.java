package br.com.wdc.petshop.api.impl.user;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.user.UserGet;
import br.com.wdc.petshop.api.user.UserQuery.UserRow;

/** A user, for any member of the staff. */
public final class UserGetImpl implements ApiCall<UserGet, UserRow> {

    private final ApiContext context;

    private final Repos repos;

    UserGetImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public UserRow run(UserGet action) {
        this.context.requireUser();
        return AuxUserRows.rowOf(new AuxUserLookup(this.repos).find(action.userId()));
    }
}

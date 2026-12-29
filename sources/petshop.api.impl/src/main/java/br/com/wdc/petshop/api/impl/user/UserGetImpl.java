package br.com.wdc.petshop.api.impl.user;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.user.UserGet;
import br.com.wdc.petshop.api.user.UserQuery.UserRow;

/** A user, for any member of the staff. */
public final class UserGetImpl implements ApiImpl<UserGet, UserRow> {

    @Override
    public UserRow run(UserGet action, ApiContext context) {
        var repos = Repos.of(context);
        context.requireUser();
        return AuxUserRows.rowOf(new AuxUserLookup(repos).find(action.userId()));
    }
}

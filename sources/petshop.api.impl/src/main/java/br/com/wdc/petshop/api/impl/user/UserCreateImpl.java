package br.com.wdc.petshop.api.impl.user;

import br.com.wdc.framework.api.security.PasswordVerifiers;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.user.UserCreate;
import br.com.wdc.petshop.api.user.UserQuery.UserRow;
import br.com.wdc.petshop.api.user.UserStructs;
import br.com.wdc.petshop.domain.user.User;

/** Registers a user: a login no one has; without a password, the demonstration's. */
public final class UserCreateImpl implements ApiCall<UserCreate, UserRow> {

    private final ApiContext context;

    private final Repos repos;

    UserCreateImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public UserRow run(UserCreate action) {
        this.context.requireRole(UserCreate.ROLES);
        var fields = AuxUserFieldsReader.required(action.fields());
        var name = AuxUserFieldsReader.name(fields);
        var login = new AuxUserFieldsReader(this.repos).login(fields);
        var profile = AuxUserFieldsReader.profile(fields);
        var units = new AuxUserFieldsReader(this.repos).units(fields);
        var password = AuxUserFieldsReader.password(fields);
        var user = new User()
                .withName(name)
                .withLogin(login)
                .withProfile(profile)
                .withUnits(units)
                .withPassword(password != null ? password
                        : PasswordVerifiers.fromPassword(UserStructs.DEMO_PASSWORD));
        this.repos.users()
                .insert(user);
        return AuxUserRows.rowOf(new AuxUserLookup(this.repos).find(user.id()));
    }
}

package br.com.wdc.petshop.api.impl.user;

import br.com.wdc.framework.api.security.PasswordVerifiers;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.user.UserCreate;
import br.com.wdc.petshop.api.user.UserQuery.UserRow;
import br.com.wdc.petshop.api.user.UserStructs;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.user.UserRepository;

/** Registers a user: a login no one has; without a password, the demonstration's. */
public final class UserCreateImpl implements ApiImpl<UserCreate, UserRow> {

    @Override
    public UserRow run(UserCreate action, ApiContext context) {
        context.requireRole(UserCreate.ROLES);
        var fields = AuxUserFieldsReader.required(action.fields());
        var name = AuxUserFieldsReader.name(fields);
        var login = new AuxUserFieldsReader().login(fields);
        var profile = AuxUserFieldsReader.profile(fields);
        var units = new AuxUserFieldsReader().units(fields);
        var password = AuxUserFieldsReader.password(fields);
        var user = new User().withName(name)
                .withLogin(login)
                .withProfile(profile)
                .withUnits(units)
                .withPassword(password != null ? password
                        : PasswordVerifiers.fromPassword(UserStructs.DEMO_PASSWORD));
        UserRepository.BEAN.get()
                .insert(user);
        return AuxUserRows.rowOf(new AuxUserLookup().find(user.id()));
    }
}

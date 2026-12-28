package br.com.wdc.petshop.api.impl.user;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.user.UserQuery.UserRow;
import br.com.wdc.petshop.api.user.UserStructs;
import br.com.wdc.petshop.api.user.UserUpdate;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.user.UserRepository;

/**
 * Saves a user: a manager anyone's name, profile, units and password; the others, their own name and password (what
 * else they send is not theirs to change, and stays). Nobody changes their own profile; the login does not change.
 */
public final class UserUpdateImpl implements ApiImpl<UserUpdate, UserRow> {

    @Override
    public UserRow run(UserUpdate action, ApiContext context) {
        var caller = context.requireUser();
        var stored = Users.find(action.userId());
        var self = stored.id()
                .equals(caller.userId());
        var manager = caller.roles()
                .stream()
                .anyMatch(UserStructs.WRITERS::contains);
        if (!self && !manager) {
            throw new ApiException(UserStructs.Error.NOT_YOURSELF);
        }
        var fields = Users.required(action.fields());
        var name = Users.name(fields);
        var profile = manager ? Users.profile(fields) : stored.profile();
        if (self && profile != stored.profile()) {
            throw new ApiException(UserStructs.Error.OWN_PROFILE);
        }
        var units = manager ? Users.units(fields) : stored.units();
        var password = Users.password(fields);
        var pv = ProjectionValues.INSTANCE;
        var projection = Users.projection()
                .withPassword(pv.str);
        var changed = new User().withId(stored.id())
                .withLogin(stored.login())
                .withName(name)
                .withProfile(profile)
                .withUnits(units)
                .withPassword(password);
        UserRepository.BEAN.get()
                .update(changed, stored, projection);
        return Users.rowOf(Users.find(stored.id()));
    }
}

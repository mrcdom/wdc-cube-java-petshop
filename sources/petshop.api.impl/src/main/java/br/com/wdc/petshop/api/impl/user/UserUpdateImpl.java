package br.com.wdc.petshop.api.impl.user;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.domain.security.SecurityContext;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.user.UserQuery.UserRow;
import br.com.wdc.petshop.api.user.UserStructs;
import br.com.wdc.petshop.api.user.UserUpdate;
import br.com.wdc.petshop.domain.user.User;

/**
 * Saves a user: a manager anyone's name, profile, units and password; the others, their own name and password (what
 * else they send is not theirs to change, and stays). Nobody changes their own profile; the login does not change.
 */
public final class UserUpdateImpl implements ApiCall<UserUpdate, UserRow> {

    private final ApiContext context;

    /** Who calls: checked before the transaction opens. */
    private final SecurityContext caller;

    private final Repos repos;

    UserUpdateImpl(ApiContext context) {
        this.caller = context.requireUser();
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public UserRow run(UserUpdate action) {
        var stored = new AuxUserLookup(this.repos).find(action.userId());
        var self = stored.id()
                .equals(this.caller.userId());
        var manager = UserStructs.Profile.holds(this.caller.roles(), UserStructs.WRITERS);
        if (!self && !manager) {
            throw new ApiException(UserStructs.Error.NOT_YOURSELF);
        }
        var fields = AuxUserFieldsReader.required(action.fields());
        var name = AuxUserFieldsReader.name(fields);
        var profile = manager ? AuxUserFieldsReader.profile(fields) : stored.profile();
        if (self && profile != stored.profile()) {
            throw new ApiException(UserStructs.Error.OWN_PROFILE);
        }
        var units = manager ? new AuxUserFieldsReader(this.repos).units(fields) : stored.units();
        var password = AuxUserFieldsReader.password(fields);
        var projection = AuxUserRows.projection()
                .withPassword(PV.str);
        var changed = new User()
                .withId(stored.id())
                .withLogin(stored.login())
                .withName(name)
                .withProfile(profile)
                .withUnits(units)
                .withPassword(password);
        this.repos.users()
                .update(changed, stored, projection);
        return AuxUserRows.rowOf(new AuxUserLookup(this.repos).find(stored.id()));
    }
}

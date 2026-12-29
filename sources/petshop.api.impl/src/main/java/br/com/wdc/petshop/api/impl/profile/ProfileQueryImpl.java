package br.com.wdc.petshop.api.impl.profile;

import java.util.List;

import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.profile.ProfileQuery.UnitSummary;
import br.com.wdc.petshop.api.profile.ProfileQuery;
import br.com.wdc.petshop.api.user.UserStructs;
import br.com.wdc.petshop.domain.security.Profile;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitCriteria;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.user.UserAvatar;

/** Who is signed in: always the session's user, whatever else the request says. */
public final class ProfileQueryImpl implements ApiImpl<ProfileQuery, ProfileQuery.Profile> {

    @Override
    public ProfileQuery.Profile run(ProfileQuery action, ApiContext context) {
        var repos = Repos.of(context);
        var userId = context.requireUser()
                .userId();
        var pv = ProjectionValues.INSTANCE;
        var user = repos.users()
                .fetchById(userId, new User()
                        .withId(pv.i64)
                        .withLogin(pv.str)
                        .withName(pv.str)
                        .withProfile(Profile.MANAGER) // a projection asks for a field by giving it a value
                        .withUnits(pv.singletonList(new Unit()
                                .withId(pv.i64)
                                .withName(pv.str)
                                .withCity(pv.str)
                                .withState(pv.str), new UnitCriteria())));
        if (user == null) {
            // the session outlived its user (deleted meanwhile): it ends
            throw new ApiException(Api.Error.SESSION_EXPIRED);
        }
        var units = user.units() == null ? List.<UnitSummary>of()
                : user.units()
                        .stream()
                        .map(unit -> new UnitSummary(unit.id(), unit.name(), unit.city(), unit.state()))
                        .toList();
        return new ProfileQuery.Profile(user.id(), user.login(), user.name(), Codes.as(UserStructs.Profile.class, user
                .profile()), UserAvatar.initialsOf(user.name()), UserAvatar.hueOf(user.id()), units);
    }
}

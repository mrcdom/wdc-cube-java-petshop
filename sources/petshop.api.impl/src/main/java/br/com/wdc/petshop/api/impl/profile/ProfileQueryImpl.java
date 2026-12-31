package br.com.wdc.petshop.api.impl.profile;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.util.List;

import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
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
public final class ProfileQueryImpl implements ApiCall<ProfileQuery, ProfileQuery.Profile> {

    private final ApiContext context;

    /** The session's user, whatever the action says: the call is theirs. */
    private final long userId;

    private final Repos repos;

    ProfileQueryImpl(ApiContext context) {
        this.userId = context.requireUser()
                .userId();
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public ProfileQuery.Profile run(ProfileQuery action) {
        var user = this.repos.users()
                .fetchById(this.userId, new User()
                        .withId(PV.i64)
                        .withLogin(PV.str)
                        .withName(PV.str)
                        .withProfile(Profile.MANAGER) // a projection asks for a field by giving it a value
                        .withUnits(PV.singletonList(new Unit()
                                .withId(PV.i64)
                                .withName(PV.str)
                                .withCity(PV.str)
                                .withState(PV.str), new UnitCriteria())));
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

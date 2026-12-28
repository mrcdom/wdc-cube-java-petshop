package br.com.wdc.petshop.api.impl.user;

import java.util.List;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.user.UserQuery.UserRow;
import br.com.wdc.petshop.api.user.UserStructs;
import br.com.wdc.petshop.domain.security.Profile;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitCriteria;
import br.com.wdc.petshop.domain.user.User;

/** A user mapped: the projection with their units, and their row. */
final class AuxUserRows {

    private AuxUserRows() {
    }

    /** A user with their units. */
    static User projection() {
        var pv = ProjectionValues.INSTANCE;
        return new User().withId(pv.i64)
                .withLogin(pv.str)
                .withName(pv.str)
                .withProfile(Profile.MANAGER)
                .withUnits(pv.singletonList(new Unit().withId(pv.i64), new UnitCriteria()));
    }

    static UserRow rowOf(User user) {
        return new UserRow(user.id(), user.login(), user.name(), Codes.as(UserStructs.Profile.class, user.profile()),
                unitIdsOf(user));
    }

    static List<Long> unitIdsOf(User user) {
        return user.units() == null ? List.of()
                : user.units()
                        .stream()
                        .map(Unit::id)
                        .toList();
    }

}

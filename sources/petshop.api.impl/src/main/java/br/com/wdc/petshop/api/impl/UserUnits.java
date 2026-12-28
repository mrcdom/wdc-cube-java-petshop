package br.com.wdc.petshop.api.impl;

import java.util.List;

import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitCriteria;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.user.UserRepository;

/** The units the caller works in: what an action of a unit's data checks the unit asked for against. */
public final class UserUnits {

    private UserUnits() {
    }

    /** The caller's units, by key; a session that outlived its user ends. */
    public static List<Long> of(ApiContext context) {
        var userId = context.requireUser()
                .userId();
        var pv = ProjectionValues.INSTANCE;
        var user = UserRepository.BEAN.get()
                .fetchById(userId, new User().withId(pv.i64)
                        .withUnits(pv.singletonList(new Unit().withId(pv.i64), new UnitCriteria())));
        if (user == null) {
            throw new ApiException(Api.Error.SESSION_EXPIRED);
        }
        return user.units() == null ? List.of()
                : user.units()
                        .stream()
                        .map(Unit::id)
                        .toList();
    }

    /** The unit asked for, one of the caller's; their first when none is asked; {@code notYours} otherwise. */
    public static long chosen(Long asked, ApiContext context, ApiError notYours) {
        var units = of(context);
        var unitId = asked != null ? asked : units.isEmpty() ? null : units.get(0);
        if (unitId == null || !units.contains(unitId)) {
            throw new ApiException(notYours);
        }
        return unitId;
    }
}

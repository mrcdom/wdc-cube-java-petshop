package br.com.wdc.petshop.api.impl.user;

import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.user.UserQuery.UserRow;
import br.com.wdc.petshop.api.user.UserQuery;
import br.com.wdc.petshop.api.user.UserStructs;
import br.com.wdc.petshop.domain.security.Profile;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitCriteria;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.user.UserCriteria;
import br.com.wdc.petshop.domain.user.UserRepository;

/** The users of the staff, by name, for any member of it (the sellers of the sales' filter). */
public final class UserQueryImpl implements ApiImpl<UserQuery, List<UserRow>> {

    /** The most users the chain has. */
    static final int MOST = 1000;

    @Override
    public List<UserRow> run(UserQuery action, ApiContext context) {
        context.requireUser();
        var pv = ProjectionValues.INSTANCE;
        var collator = Collator.getInstance(Locale.forLanguageTag(context.language()));
        collator.setStrength(Collator.PRIMARY);
        return UserRepository.BEAN.get()
                .fetch(new UserCriteria().withProjection(new User().withId(pv.i64)
                        .withLogin(pv.str)
                        .withName(pv.str)
                        .withProfile(Profile.MANAGER)
                        .withUnits(pv.singletonList(new Unit().withId(pv.i64), new UnitCriteria()))), 0, MOST)
                .stream()
                .sorted(Comparator.comparing((User user) -> user.name() == null ? "" : user.name(), collator)
                        .thenComparing(User::id))
                .map(user -> new UserRow(user.id(), user.login(), user.name(), Codes.as(UserStructs.Profile.class, user
                        .profile()), user.units() == null ? List.of()
                                : user.units()
                                        .stream()
                                        .map(Unit::id)
                                        .toList()))
                .toList();
    }
}

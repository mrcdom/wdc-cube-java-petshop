package br.com.wdc.petshop.domain.user;

import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.petshop.domain.security.Profile;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitCriteria;

public interface UserRepository extends Repository<User, UserCriteria, Long> {

    AtomicReference<UserRepository> BEAN = new AtomicReference<>();

    /**
     * What a read brings when the criteria does not say: the user's fields and the keys and names of their units, but
     * the password, whose verifier only the sign-in reads.
     */
    @Override
    default User newProjection() {
        var pv = ProjectionValues.INSTANCE;
        return new User()
                .withId(pv.i64)
                .withLogin(pv.str)
                .withName(pv.str)
                // a projection asks for a field by giving it a value: any profile asks for the profile
                .withProfile(Profile.MANAGER)
                .withUnits(pv.singletonList(new Unit()
                        .withId(pv.i64)
                        .withName(pv.str), new UnitCriteria()));
    }

    /** Lookup by key; {@code null} projects {@link #newProjection()}. {@code null} when there is no such user. */
    @Override
    default User fetchById(Long userId, User projection) {
        if (userId == null) {
            return null;
        }
        var found = fetch(new UserCriteria()
                .withUserId(userId)
                .withProjection(projection != null ? projection : newProjection()), 0, 1);
        return found.isEmpty() ? null : found.get(0);
    }
}

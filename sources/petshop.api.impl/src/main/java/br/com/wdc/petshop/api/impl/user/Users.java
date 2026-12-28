package br.com.wdc.petshop.api.impl.user;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.security.PasswordVerifiers;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.user.UserQuery.UserRow;
import br.com.wdc.petshop.api.user.UserStructs;
import br.com.wdc.petshop.api.user.UserStructs.UserFields;
import br.com.wdc.petshop.domain.security.Profile;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitCriteria;
import br.com.wdc.petshop.domain.unit.UnitRepository;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.user.UserCriteria;
import br.com.wdc.petshop.domain.user.UserRepository;

/** What the subject's actions share: a user, their row, and the fields of a save read and checked. */
final class Users {

    /** A new user's password when none is given: the demonstration's. */
    static final String DEMO_PASSWORD = "petshop";

    private static final Pattern LOGIN = Pattern.compile("[a-z0-9._-]{3,20}");

    private Users() {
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

    /** The user; otherwise, not found. */
    static User find(Long userId) {
        var user = userId == null ? null
                : UserRepository.BEAN.get()
                        .fetchById(userId, projection());
        if (user == null) {
            throw new ApiException(UserStructs.Error.USER_NOT_FOUND);
        }
        return user;
    }

    static UserRow rowOf(User user) {
        return new UserRow(user.id(), user.login(), user.name(), user.profile() == null ? null
                : user.profile()
                        .name(), unitIdsOf(user));
    }

    static List<Long> unitIdsOf(User user) {
        return user.units() == null ? List.of()
                : user.units()
                        .stream()
                        .map(Unit::id)
                        .toList();
    }

    static String name(UserFields fields) {
        var name = fields.name() == null ? "" : fields.name()
                .strip();
        if (name.length() < 3 || name.length() > 60) {
            throw new ApiException(UserStructs.Error.INVALID_NAME);
        }
        return name;
    }

    static String login(UserFields fields) {
        var login = fields.login() == null ? "" : fields.login()
                .strip()
                .toLowerCase();
        if (!LOGIN.matcher(login)
                .matches()) {
            throw new ApiException(UserStructs.Error.INVALID_LOGIN);
        }
        if (UserRepository.BEAN.get()
                .count(new UserCriteria().withLogin(login)) > 0) {
            throw new ApiException(UserStructs.Error.LOGIN_TAKEN, Map.of("login", login));
        }
        return login;
    }

    static Profile profile(UserFields fields) {
        if (fields.profile() == null || !UserStructs.PROFILES.contains(fields.profile())) {
            throw new ApiException(UserStructs.Error.INVALID_PROFILE);
        }
        return Profile.valueOf(fields.profile());
    }

    /** The units: at least one, each existing, without repetition, in the order given. */
    static List<Unit> units(UserFields fields) {
        var ids = new LinkedHashSet<Long>();
        if (fields.unitIds() != null) {
            for (var id : fields.unitIds()) {
                if (id != null) {
                    ids.add(id);
                }
            }
        }
        var units = UnitRepository.BEAN.get();
        if (ids.isEmpty() || ids.stream()
                .anyMatch(id -> units.count(new UnitCriteria().withUnitId(id)) == 0)) {
            throw new ApiException(UserStructs.Error.INVALID_UNITS);
        }
        return ids.stream()
                .map(id -> new Unit().withId(id))
                .toList();
    }

    /** The password's verifier; {@code null} when none was given. */
    static String password(UserFields fields) {
        if (fields.password() == null || fields.password()
                .isEmpty()) {
            return null;
        }
        if (fields.password()
                .length() < 6 || fields.password()
                        .length() > 64) {
            throw new ApiException(UserStructs.Error.INVALID_PASSWORD);
        }
        return PasswordVerifiers.fromPassword(fields.password());
    }

    static UserFields required(UserFields fields) {
        if (fields == null) {
            throw new ApiException(UserStructs.Error.INVALID_NAME);
        }
        return fields;
    }
}

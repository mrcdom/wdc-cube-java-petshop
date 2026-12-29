package br.com.wdc.petshop.api.impl.user;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.security.PasswordVerifiers;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.user.UserStructs;
import br.com.wdc.petshop.api.user.UserStructs.UserFields;
import br.com.wdc.petshop.domain.security.Profile;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitCriteria;
import br.com.wdc.petshop.domain.unit.UnitRepository;
import br.com.wdc.petshop.domain.user.UserCriteria;
import br.com.wdc.petshop.domain.user.UserRepository;

/**
 * What a user's save writes, read from what was sent: the name, a login no one has, the profile, the units (each
 * there), a new password's verifier.
 */
final class AuxUserFieldsReader {

    private static final Pattern LOGIN = Pattern.compile("[a-z0-9._-]{3,20}");

    private final UserRepository users;

    private final UnitRepository units;

    AuxUserFieldsReader(Repos repos) {
        this.users = repos.users();
        this.units = repos.units();
    }

    static UserFields required(UserFields fields) {
        if (fields == null) {
            throw new ApiException(UserStructs.Error.INVALID_NAME);
        }
        return fields;
    }

    static String name(UserFields fields) {
        var name = fields.name() == null ? ""
                : fields.name()
                        .strip();
        if (name.length() < 3 || name.length() > 60) {
            throw new ApiException(UserStructs.Error.INVALID_NAME);
        }
        return name;
    }

    String login(UserFields fields) {
        var login = fields.login() == null ? ""
                : fields.login()
                        .strip()
                        .toLowerCase(java.util.Locale.ROOT);
        if (!LOGIN.matcher(login)
                .matches()) {
            throw new ApiException(UserStructs.Error.INVALID_LOGIN);
        }
        if (this.users.count(new UserCriteria().withLogin(login)) > 0) {
            throw new ApiException(UserStructs.Error.LOGIN_TAKEN, Map.of("login", login));
        }
        return login;
    }

    static Profile profile(UserFields fields) {
        if (fields.profile() == null) {
            throw new ApiException(UserStructs.Error.INVALID_PROFILE);
        }
        return Codes.as(Profile.class, fields.profile());
    }

    /** The units: at least one, each existing, without repetition, in the order given. */
    List<Unit> units(UserFields fields) {
        var ids = new LinkedHashSet<Long>();
        if (fields.unitIds() != null) {
            for (var id : fields.unitIds()) {
                if (id != null) {
                    ids.add(id);
                }
            }
        }
        // every unit there, in one query
        if (ids.isEmpty() || this.units
                .count(new UnitCriteria().withUnitId(unitId -> unitId.in(List.copyOf(ids)))) != ids.size()) {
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
                .length() < 6
                || fields.password()
                        .length() > 64) {
            throw new ApiException(UserStructs.Error.INVALID_PASSWORD);
        }
        return PasswordVerifiers.fromPassword(fields.password());
    }
}

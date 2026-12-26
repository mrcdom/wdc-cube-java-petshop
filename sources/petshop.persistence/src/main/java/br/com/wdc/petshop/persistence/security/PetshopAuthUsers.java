package br.com.wdc.petshop.persistence.security;

import static br.com.wdc.petshop.persistence.scheme.Tables.EN_USER;

import java.util.List;

import org.jooq.Condition;

import br.com.wdc.framework.auth.AuthUser;
import br.com.wdc.framework.auth.AuthUsers;
import br.com.wdc.framework.domain.security.LoginKey;
import br.com.wdc.petshop.persistence.PetshopDSLContext;
import br.com.wdc.petshop.persistence.repository.UserRepositoryImpl;

/**
 * The staff as the sign-in reads them (framework ADR 0105): the login, the verifier, and the profile as the session's
 * only role.
 */
public final class PetshopAuthUsers implements AuthUsers {

    @Override
    public AuthUser byLogin(String login) {
        return login == null ? null : find(EN_USER.LOGIN_KEY.eq(LoginKey.of(login)));
    }

    @Override
    public AuthUser byId(long userId) {
        return find(EN_USER.ID.eq(userId));
    }

    private static AuthUser find(Condition which) {
        var row = PetshopDSLContext.current()
                .select(EN_USER.ID, EN_USER.LOGIN, EN_USER.NAME, EN_USER.PASSWORD, EN_USER.PROFILE)
                .from(EN_USER)
                .where(which)
                .fetchOne();
        if (row == null) {
            return null;
        }
        return new AuthUser(row.value1(), row.value2(), row.value3(), row.value4(), List.of(row.value5()),
                UserRepositoryImpl.sessionStampOf(row.value2(), row.value5(), row.value4()));
    }
}

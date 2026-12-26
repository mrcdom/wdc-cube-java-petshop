package br.com.wdc.petshop.api.impl.account;

import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.commons.lang.Spaces;
import br.com.wdc.petshop.api.account.PasswordRecover;

/**
 * The recovery of a password, simulated: a login must come; nothing is sent, and the answer is the same whether or not
 * it names anyone (it tells nobody which logins exist).
 */
public final class PasswordRecoverImpl implements ApiImpl<PasswordRecover, Void> {

    @Override
    public Void run(PasswordRecover action, ApiContext context) {
        if (Spaces.isBlank(action.login())) {
            throw new ApiException(Api.Error.INVALID_INPUT);
        }
        return null;
    }
}

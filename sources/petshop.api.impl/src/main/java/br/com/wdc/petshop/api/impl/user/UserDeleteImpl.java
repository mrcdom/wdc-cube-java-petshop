package br.com.wdc.petshop.api.impl.user;

import java.time.LocalDateTime;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.domain.security.SecurityContext;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.user.UserDelete;
import br.com.wdc.petshop.api.user.UserStructs;
import br.com.wdc.petshop.domain.user.UserCriteria;
import br.com.wdc.petshop.domain.visit.VisitCriteria;
import br.com.wdc.petshop.domain.visit.VisitStatus;

/** Deletes a user: never oneself, nor a professional with visits ahead not cancelled. */
public final class UserDeleteImpl implements ApiCall<UserDelete, Void> {

    private final ApiContext context;

    /** Who calls: checked before the transaction opens. */
    private final SecurityContext caller;

    private final Repos repos;

    UserDeleteImpl(ApiContext context) {
        this.caller = context.requireRole(UserDelete.ROLES);
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public Void run(UserDelete action) {
        var stored = new AuxUserLookup(this.repos).find(action.userId());
        if (stored.id()
                .equals(this.caller.userId())) {
            throw new ApiException(UserStructs.Error.DELETE_SELF);
        }
        var now = LocalDateTime.now(this.context.clock());
        var ahead = this.repos.visits()
                .count(new VisitCriteria()
                        .withProfessionalId(professionalId -> professionalId.eq(stored.id()))
                        .withStart(start -> start.gt(now))
                        .withStatus(status -> status.ne(VisitStatus.CANCELLED)));
        if (ahead > 0) {
            throw new ApiException(UserStructs.Error.HAS_VISITS);
        }
        this.repos.users()
                .delete(new UserCriteria().withUserId(stored.id()));
        return null;
    }
}

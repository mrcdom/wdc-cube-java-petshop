package br.com.wdc.petshop.api.impl.user;

import java.time.LocalDateTime;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.user.UserDelete;
import br.com.wdc.petshop.api.user.UserStructs;
import br.com.wdc.petshop.domain.user.UserCriteria;
import br.com.wdc.petshop.domain.user.UserRepository;
import br.com.wdc.petshop.domain.visit.VisitCriteria;
import br.com.wdc.petshop.domain.visit.VisitRepository;
import br.com.wdc.petshop.domain.visit.VisitStatus;

/** Deletes a user: never oneself, nor a professional with visits ahead not cancelled. */
public final class UserDeleteImpl implements ApiImpl<UserDelete, Void> {

    @Override
    public Void run(UserDelete action, ApiContext context) {
        var caller = context.requireRole(UserDelete.ROLES);
        var stored = new AuxUserLookup().find(action.userId());
        if (stored.id()
                .equals(caller.userId())) {
            throw new ApiException(UserStructs.Error.DELETE_SELF);
        }
        var now = LocalDateTime.now(context.clock());
        var ahead = VisitRepository.BEAN.get()
                .with(PetshopAmbients.of(context))
                .fetch(new VisitCriteria().professionalId()
                        .eq(stored.id())
                        .start()
                        .gt(now), 0, 1000)
                .stream()
                .anyMatch(visit -> visit.status() != VisitStatus.CANCELLED);
        if (ahead) {
            throw new ApiException(UserStructs.Error.HAS_VISITS);
        }
        UserRepository.BEAN.get()
                .delete(new UserCriteria().withUserId(stored.id()));
        return null;
    }
}

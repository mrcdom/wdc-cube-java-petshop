package br.com.wdc.petshop.api.impl.user;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.user.UserStructs;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.user.UserRepository;

/** Finds a user; {@code USER_NOT_FOUND} when there is none. */
final class AuxUserLookup {

    private final UserRepository users;

    AuxUserLookup(Repos repos) {
        this.users = repos.users();
    }

    /** The user; otherwise, not found. */
    User find(Long userId) {
        var user = userId == null ? null
                : this.users.fetchById(userId, AuxUserRows.projection());
        if (user == null) {
            throw new ApiException(UserStructs.Error.USER_NOT_FOUND);
        }
        return user;
    }
}

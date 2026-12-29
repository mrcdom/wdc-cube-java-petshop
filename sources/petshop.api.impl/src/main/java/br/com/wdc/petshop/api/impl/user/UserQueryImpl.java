package br.com.wdc.petshop.api.impl.user;

import java.util.Comparator;
import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.user.UserQuery.UserRow;
import br.com.wdc.petshop.api.user.UserQuery;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.user.UserCriteria;
import br.com.wdc.petshop.i18n.Collation;

/** The users of the staff, by name, for any member of it (the sellers of the sales' filter). */
public final class UserQueryImpl implements ApiCall<UserQuery, List<UserRow>> {

    /** The most users the chain has. */
    static final int MOST = 1000;

    private final ApiContext context;

    private final Repos repos;

    UserQueryImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public List<UserRow> run(UserQuery action) {
        this.context.requireUser();
        var collator = Collation.of(this.context.language());
        return this.repos.users()
                .fetch(new UserCriteria().withProjection(AuxUserRows.projection()), 0, MOST)
                .stream()
                .sorted(Comparator.comparing((User user) -> user.name() == null ? "" : user.name(), collator)
                        .thenComparing(User::id))
                .map(AuxUserRows::rowOf)
                .toList();
    }
}

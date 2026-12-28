package br.com.wdc.petshop.api.user;

import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.user.UserStructs.Profile;

/** Deletes a user (profile MANAGER): never oneself, nor a professional with visits ahead. */
public final class UserDelete implements ApiAction<UserDelete.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(UserStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long userId;

    public UserDelete() {
        this(null);
    }

    private UserDelete(Long userId) {
        this.userId = userId;
    }

    /** The user. */
    public UserDelete withUserId(Long userId) {
        return new UserDelete(userId);
    }

    public Long userId() {
        return userId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers: no body.
     *
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(ApiTiming timing) {
    }

    /** {@code DELETE /users/{userId}}. */
    public static final class Contract extends ActionContract<UserDelete, Void, Outcome> {

        private final ActionParam<Long> userId = path("userId", ParamType.LONG, "The user");

        private Contract() {
            super(HttpMethod.DELETE, "/users/{userId}", "user",
                    "Deletes a user (profile MANAGER)",
                    ActionAnswer.none(),
                    Api.Error.FORBIDDEN,
                    UserStructs.Error.USER_NOT_FOUND,
                    UserStructs.Error.DELETE_SELF,
                    UserStructs.Error.HAS_VISITS);
        }

        @Override
        protected void write(ActionRequest request, UserDelete action) {
            request.set(this.userId, action.userId());
        }

        @Override
        protected UserDelete read(ActionRequest request) {
            return new UserDelete()
                    .withUserId(request.get(this.userId));
        }

        @Override
        protected Outcome outcome(ApiReply<Void> reply) {
            return new Outcome(reply.timing());
        }
    }
}

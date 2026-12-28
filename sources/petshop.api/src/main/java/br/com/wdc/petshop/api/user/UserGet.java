package br.com.wdc.petshop.api.user;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.user.UserQuery.UserRow;

/** A user. */
public final class UserGet implements ApiAction<UserGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    /**
     * What it answers.
     *
     * @param user the user
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(UserRow user, ApiTiming timing) {
    }

    private final Long userId;

    public UserGet() {
        this(null);
    }

    private UserGet(Long userId) {
        this.userId = userId;
    }

    /** The user. */
    public UserGet withUserId(Long userId) {
        return new UserGet(userId);
    }

    public Long userId() {
        return userId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /** {@code GET /users/{userId}}. */
    public static final class Contract extends ActionContract<UserGet, UserRow, Outcome> {

        private final ActionParam<Long> userId = path("userId", ParamType.LONG, "The user");

        private Contract() {
            super(HttpMethod.GET, "/users/{userId}", "user",
                    "A user",
                    ActionAnswer.of(UserRow.CODEC, UserRow.class),
                    UserStructs.Error.USER_NOT_FOUND);
        }

        @Override
        protected void write(ActionRequest request, UserGet action) {
            request.set(this.userId, action.userId());
        }

        @Override
        protected UserGet read(ActionRequest request) {
            return new UserGet()
                    .withUserId(request.get(this.userId));
        }

        @Override
        protected Outcome outcome(ApiReply<UserRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}

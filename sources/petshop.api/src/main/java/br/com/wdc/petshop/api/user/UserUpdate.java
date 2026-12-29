package br.com.wdc.petshop.api.user;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.user.UserQuery.UserRow;
import br.com.wdc.petshop.api.user.UserStructs.UserFields;

/**
 * Saves a user: a manager anyone's name, profile, units and password; the others, their own name and password. Nobody
 * changes their own profile; the login does not change.
 */
public final class UserUpdate implements ApiAction<UserUpdate.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long userId;

    private final UserFields fields;

    public UserUpdate() {
        this(null, null);
    }

    private UserUpdate(Long userId, UserFields fields) {
        this.userId = userId;
        this.fields = fields;
    }

    /** The user. */
    public UserUpdate withUserId(Long userId) {
        return new UserUpdate(userId, fields);
    }

    public Long userId() {
        return userId;
    }

    /** What the save writes. */
    public UserUpdate withFields(UserFields fields) {
        return new UserUpdate(userId, fields);
    }

    public UserFields fields() {
        return fields;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param user   the user as they now stand
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(UserRow user, ApiTiming timing) {
    }

    /** {@code PUT /users/{userId}}. */
    public static final class Contract extends ActionContract<UserUpdate, UserRow, Outcome> {

        private final ActionParam<Long> userId = path("userId", ParamType.LONG, "The user");
        private final ActionBody<UserFields> fields = body(UserFields.CODEC, UserFields.class, "What the save writes");

        private Contract() {
            super(HttpMethod.PUT, "/users/{userId}", "user",
                    "Saves a user",
                    ActionAnswer.of(UserRow.CODEC, UserRow.class),
                    UserStructs.Error.USER_NOT_FOUND,
                    UserStructs.Error.NOT_YOURSELF,
                    UserStructs.Error.OWN_PROFILE,
                    UserStructs.Error.INVALID_NAME,
                    UserStructs.Error.INVALID_PROFILE,
                    UserStructs.Error.INVALID_UNITS,
                    UserStructs.Error.INVALID_PASSWORD);
        }

        @Override
        protected void write(ActionRequest request, UserUpdate action) {
            request.set(this.userId, action.userId());
            request.setBody(this.fields, action.fields());
        }

        @Override
        protected UserUpdate read(ActionRequest request) {
            return new UserUpdate()
                    .withUserId(request.get(this.userId))
                    .withFields(request.body(this.fields));
        }

        @Override
        protected Outcome outcome(ApiReply<UserRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}

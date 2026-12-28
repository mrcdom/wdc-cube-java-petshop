package br.com.wdc.petshop.api.user;

import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.petshop.api.user.UserQuery.UserRow;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.api.user.UserStructs.UserFields;

/** Registers a user (profile MANAGER): a login no one has; without a password, the demonstration's. */
public final class UserCreate implements ApiAction<UserCreate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(UserStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final UserFields fields;

    public UserCreate() {
        this(null);
    }

    private UserCreate(UserFields fields) {
        this.fields = fields;
    }

    /** What the save writes. */
    public UserCreate withFields(UserFields fields) {
        return new UserCreate(fields);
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
     * @param user the user registered
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(UserRow user, ApiTiming timing) {
    }

    /** {@code POST /users}. */
    public static final class Contract extends ActionContract<UserCreate, UserRow, Outcome> {

        private final ActionBody<UserFields> fields = body(UserFields.CODEC, UserFields.class, "What the save writes");

        private Contract() {
            super(HttpMethod.POST, "/users", "user",
                    "Registers a user (profile MANAGER)",
                    ActionAnswer.of(UserRow.CODEC, UserRow.class),
                    Api.Error.FORBIDDEN,
                    UserStructs.Error.INVALID_LOGIN,
                    UserStructs.Error.LOGIN_TAKEN,
                    UserStructs.Error.INVALID_NAME,
                    UserStructs.Error.INVALID_PROFILE,
                    UserStructs.Error.INVALID_UNITS,
                    UserStructs.Error.INVALID_PASSWORD);
        }

        @Override
        protected void write(ActionRequest request, UserCreate action) {
            request.setBody(this.fields, action.fields());
        }

        @Override
        protected UserCreate read(ActionRequest request) {
            return new UserCreate()
                    .withFields(request.body(this.fields));
        }

        @Override
        protected Outcome outcome(ApiReply<UserRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}

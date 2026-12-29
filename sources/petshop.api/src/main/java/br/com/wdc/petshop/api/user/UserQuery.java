package br.com.wdc.petshop.api.user;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.JsonRecord;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/** The users of the staff, by name. */
public final class UserQuery implements ApiAction<UserQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param users  the users
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<UserRow> users, ApiTiming timing) {
    }

    /**
     * A user of the staff
     *
     * @param id      the user's key
     * @param login   what they sign in with
     * @param name    their name
     * @param profile what they do
     * @param unitIds the units they work in
     */
    @Schema(description = "A user of the staff")
    @JsonRecord
    public record UserRow(
            @Schema(description = "The user's key") Long id,
            @Schema(description = "What they sign in with") String login,
            @Schema(description = "Their name") String name,
            @Schema(description = "What they do") Profile profile,
            @Schema(description = "The units they work in") List<Long> unitIds) {

        public static final JsonCodec<UserRow> CODEC = UserQueryUserRowCodec.INSTANCE;
    }

    /** {@code GET /users}. */
    public static final class Contract extends ActionContract<UserQuery, List<UserRow>, Outcome> {

        private Contract() {
            super(HttpMethod.GET, "/users", "user",
                    "The users",
                    ActionAnswer.listOf(UserRow.CODEC, UserRow.class));
        }

        @Override
        protected void write(ActionRequest request, UserQuery action) {
            // the action has no parameters
        }

        @Override
        protected UserQuery read(ActionRequest request) {
            return new UserQuery();
        }

        @Override
        protected Outcome outcome(ApiReply<List<UserRow>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}

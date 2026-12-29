package br.com.wdc.petshop.api.user;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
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
     * @param users the users
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<UserRow> users, ApiTiming timing) {
    }

    /**
     * A user of the staff
     *
     * @param id the user's key
     * @param login what they sign in with
     * @param name their name
     * @param profile what they do
     * @param unitIds the units they work in
     */
    @Schema(description = "A user of the staff")
    public record UserRow(
            @Schema(description = "The user's key") Long id,
            @Schema(description = "What they sign in with") String login,
            @Schema(description = "Their name") String name,
            @Schema(description = "What they do") Profile profile,
            @Schema(description = "The units they work in") List<Long> unitIds) {

        public static final JsonCodec<UserRow> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, UserRow value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("login");
                Codecs.STRING.write(out, value.login);
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("profile");
                Profile.CODEC.write(out, value.profile);
                out.name("unitIds");
                Codecs.listOf(Codecs.LONG).write(out, value.unitIds);
                out.endObject();
            }

            @Override
            public UserRow read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                String login = null;
                String name = null;
                Profile profile = null;
                List<Long> unitIds = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "login" -> login = Codecs.STRING.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "profile" -> profile = Profile.CODEC.read(in);
                    case "unitIds" -> unitIds = Codecs.listOf(Codecs.LONG).read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new UserRow(id, login, name, profile, unitIds);
            }
        };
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

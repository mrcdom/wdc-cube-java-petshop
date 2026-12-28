package br.com.wdc.petshop.api.account;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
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
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Asks for the instructions to recover a password. Simulated, as in the TypeScript pet shop: the demonstration only
 * checks that a login came, and answers the same whether or not it names anyone.
 */
public final class PasswordRecover implements ApiAction<PasswordRecover.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final String login;

    public PasswordRecover() {
        this(null);
    }

    private PasswordRecover(String login) {
        this.login = login;
    }

    /** The login of whoever forgot the password. */
    public PasswordRecover withLogin(String login) {
        return new PasswordRecover(login);
    }

    public String login() {
        return this.login;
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

    /**
     * Whose password to recover.
     *
     * @param login what they sign in with
     */
    @Schema(description = "Whose password to recover")
    public record Request(@Schema(description = "What the user signs in with") String login) {

        public static final JsonCodec<Request> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, Request value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("login");
                Codecs.STRING.write(out, value.login);
                out.endObject();
            }

            @Override
            public Request read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String login = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "login" -> login = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new Request(login);
            }
        };
    }

    /** {@code POST /session/recover}, public. */
    public static final class Contract extends ActionContract<PasswordRecover, Void, Outcome> {

        private final ActionBody<Request> request = body(Request.CODEC, Request.class, "Whose password to recover");

        private Contract() {
            super(HttpMethod.POST, "/session/recover", "account",
                    "Asks for the instructions to recover a password (simulated)", ActionAnswer.none());
            describe("Answers the same whether or not the login names anyone; a missing login is an invalid input.");
            markPublic();
        }

        @Override
        protected void write(ActionRequest request, PasswordRecover action) {
            request.setBody(this.request, new Request(action.login()));
        }

        @Override
        protected PasswordRecover read(ActionRequest request) {
            var received = request.body(this.request);
            return new PasswordRecover().withLogin(received == null ? null : received.login());
        }

        @Override
        protected Outcome outcome(ApiReply<Void> reply) {
            return new Outcome(reply.timing());
        }
    }
}

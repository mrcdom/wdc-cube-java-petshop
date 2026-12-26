package br.com.wdc.petshop.api.profile;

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
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Who is signed in, as the pet shop knows them: what the session's answer does not carry (framework ADR 0105) — the
 * login, the profile, the avatar, and the units they work in. Asked once the session starts, and again when it is
 * renewed.
 */
public final class ProfileQuery implements ApiAction<ProfileQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    /**
     * What it answers.
     *
     * @param profile who is signed in
     * @param timing  how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(Profile profile, ApiTiming timing) {
    }

    /**
     * Who is signed in.
     *
     * @param id       the user's key
     * @param login    what they sign in with
     * @param name     their name
     * @param profile  what they do: {@code MANAGER}, {@code RECEPTIONIST}, {@code VETERINARIAN}, {@code GROOMER} or
     *                 {@code CASHIER}
     * @param initials the initials of the avatar
     * @param hue      the hue of the avatar, 0 to 359
     * @param units    the units they work in, by key
     */
    public record Profile(
            @Schema(description = "The user's key") Long id,
            @Schema(description = "What the user signs in with") String login,
            @Schema(description = "The user's name") String name,
            @Schema(description = "What the user does: MANAGER, RECEPTIONIST, VETERINARIAN, GROOMER or CASHIER") String profile,
            @Schema(description = "The initials of the avatar") String initials,
            @Schema(description = "The hue of the avatar, 0 to 359") Integer hue,
            @Schema(description = "The units the user works in, by key") List<UnitSummary> units) {

        public static final JsonCodec<Profile> CODEC = new JsonCodec<>() {
            private final JsonCodec<List<UnitSummary>> unitsCodec = Codecs.listOf(UnitSummary.CODEC);

            @Override
            public void write(ExtensibleObjectOutput out, Profile value) {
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
                Codecs.STRING.write(out, value.profile);
                out.name("initials");
                Codecs.STRING.write(out, value.initials);
                out.name("hue");
                Codecs.INT.write(out, value.hue);
                out.name("units");
                this.unitsCodec.write(out, value.units);
                out.endObject();
            }

            @Override
            public Profile read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                String login = null;
                String name = null;
                String profile = null;
                String initials = null;
                Integer hue = null;
                List<UnitSummary> units = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "login" -> login = Codecs.STRING.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "profile" -> profile = Codecs.STRING.read(in);
                    case "initials" -> initials = Codecs.STRING.read(in);
                    case "hue" -> hue = Codecs.INT.read(in);
                    case "units" -> units = this.unitsCodec.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new Profile(id, login, name, profile, initials, hue, units);
            }
        };
    }

    /**
     * A unit, as a list of them shows it.
     *
     * @param id    the unit's key
     * @param name  its name
     * @param city  its city
     * @param state its state's two letters
     */
    public record UnitSummary(
            @Schema(description = "The unit's key") Long id,
            @Schema(description = "The unit's name") String name,
            @Schema(description = "The unit's city") String city,
            @Schema(description = "The unit's state, two letters") String state) {

        public static final JsonCodec<UnitSummary> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, UnitSummary value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("city");
                Codecs.STRING.write(out, value.city);
                out.name("state");
                Codecs.STRING.write(out, value.state);
                out.endObject();
            }

            @Override
            public UnitSummary read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                String name = null;
                String city = null;
                String state = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "city" -> city = Codecs.STRING.read(in);
                    case "state" -> state = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new UnitSummary(id, name, city, state);
            }
        };
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /** {@code GET /profile}. */
    public static final class Contract extends ActionContract<ProfileQuery, Profile, Outcome> {

        private Contract() {
            super(HttpMethod.GET, "/profile", "profile", "Who is signed in: the profile, the avatar and the units",
                    ActionAnswer.of(Profile.CODEC, Profile.class));
        }

        @Override
        protected void write(ActionRequest request, ProfileQuery action) {
            // no values: who asks is the session's user
        }

        @Override
        protected ProfileQuery read(ActionRequest request) {
            return new ProfileQuery();
        }

        @Override
        protected Outcome outcome(ApiReply<Profile> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}

package br.com.wdc.petshop.api.profile;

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
import br.com.wdc.petshop.api.user.UserStructs;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Who is signed in, as the pet shop knows them: what the session's answer does not carry (framework ADR 0105) — the
 * login, the profile, the avatar, and the units they work in. Asked once the session starts, and again when it is
 * renewed.
 */
public final class ProfileQuery implements ApiAction<ProfileQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    @Override
    public Contract contract() {
        return CONTRACT;
    }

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
     * @param profile  what the user does
     * @param initials the initials of the avatar
     * @param hue      the hue of the avatar, 0 to 359
     * @param units    the units they work in, by key
     */
    @JsonRecord
    public record Profile(
            @Schema(description = "The user's key") Long id,
            @Schema(description = "What the user signs in with") String login,
            @Schema(description = "The user's name") String name,
            @Schema(description = "What the user does") UserStructs.Profile profile,
            @Schema(description = "The initials of the avatar") String initials,
            @Schema(description = "The hue of the avatar, 0 to 359") Integer hue,
            @Schema(description = "The units the user works in, by key") List<UnitSummary> units) {

        public static final JsonCodec<Profile> CODEC = ProfileQueryProfileCodec.INSTANCE;
    }

    /**
     * A unit, as a list of them shows it.
     *
     * @param id    the unit's key
     * @param name  its name
     * @param city  its city
     * @param state its state's two letters
     */
    @JsonRecord
    public record UnitSummary(
            @Schema(description = "The unit's key") Long id,
            @Schema(description = "The unit's name") String name,
            @Schema(description = "The unit's city") String city,
            @Schema(description = "The unit's state, two letters") String state) {

        public static final JsonCodec<UnitSummary> CODEC = ProfileQueryUnitSummaryCodec.INSTANCE;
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

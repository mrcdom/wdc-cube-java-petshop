package br.com.wdc.petshop.api.user;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What more than one action of the subject {@code user} uses: who registers users, the profiles, the errors, and what a
 * save writes.
 */
public final class UserStructs {

    /** Who registers and deletes users. */
    public static final Set<Profile> WRITERS = Set.of(Profile.MANAGER);

    /**
     * The demonstration's password: every seeded user's, a new user's when none is given, and the one the sign-in shows.
     * Published on purpose (a demonstration), so no credential to hide.
     */
    @SuppressWarnings("java:S2068")
    public static final String DEMO_PASSWORD = "petshop";

    private UserStructs() {
    }

    /** What a user does, which says what they may do. */
    @Schema(description = "What a user does, which says what they may do")
    public enum Profile {

        /** Runs the units. */
        MANAGER,

        /** At the front desk. */
        RECEPTIONIST,

        /** Sees the animals. */
        VETERINARIAN,

        /** Bathes and grooms them. */
        GROOMER,

        /** At the register. */
        CASHIER;

        public static final JsonCodec<Profile> CODEC = Codecs.enumOf(Profile::valueOf);

        public static final ParamType<Profile> PARAM = ParamType.enumOf(values(), Profile::valueOf);

        /** The names the framework's security knows the profiles by: an action's roles, a signed-in user's. */
        public static Set<String> roles(Set<Profile> profiles) {
            var roles = new LinkedHashSet<String>();
            for (var profile : profiles) {
                roles.add(profile.name());
            }
            return Collections.unmodifiableSet(roles);
        }

        /** Whether a user who holds these roles (the framework's names) has one of the profiles. */
        public static boolean holds(Collection<String> roles, Set<Profile> profiles) {
            return roles != null && profiles.stream()
                    .anyMatch(profile -> roles.contains(profile.name()));
        }
    }

    /** The failures of the subject {@code user}. */
    public enum Error implements ApiError {

        /** No such user. */
        USER_NOT_FOUND(404, "No such user."),

        /** Changing another user without being a manager. */
        NOT_YOURSELF(403, "Only a manager changes another user."),

        /** Changing one's own profile. */
        OWN_PROFILE(400, "Nobody changes their own profile."),

        /** A login another user has (its param {@code login}). */
        LOGIN_TAKEN(409, "Another user has the login."),

        /** Deleting oneself. */
        DELETE_SELF(409, "Nobody deletes themselves."),

        /** Deleting a professional with visits ahead. */
        HAS_VISITS(409, "The user has visits ahead."),

        /** A name missing or out of length. */
        INVALID_NAME(400, "A name has 3 to 60 letters."),

        /** A login out of its format. */
        INVALID_LOGIN(400, "A login has 3 to 20 of a-z, 0-9, . _ and -."),

        /** A profile that does not exist. */
        INVALID_PROFILE(400, "No such profile."),

        /** No unit, or one that does not exist. */
        INVALID_UNITS(400, "A user works in at least one unit."),

        /** A password out of length. */
        INVALID_PASSWORD(400, "A password has 6 to 64 letters.");

        private final int status;

        private final String message;

        Error(int status, String message) {
            this.status = status;
            this.message = message;
        }

        @Override
        public String subject() {
            return "user";
        }

        @Override
        public int status() {
            return this.status;
        }

        @Override
        public String message() {
            return this.message;
        }
    }

    /**
     * What a user's save writes
     *
     * @param name their name, 3 to 60 letters
     * @param login what they sign in with, 3 to 20 of a-z, 0-9, . _ -: a new user's only
     * @param profile what they do
     * @param unitIds the units they work in: at least one
     * @param password A new password, 6 to 64 letters; null keeps it (a new user's, the demonstration's)
     */
    @Schema(description = "What a user's save writes")
    public record UserFields(
            @Schema(description = "Their name, 3 to 60 letters") String name,
            @Schema(description = "What they sign in with, 3 to 20 of a-z, 0-9, . _ -: a new user's only")
                    String login,
            @Schema(description = "What they do") Profile profile,
            @Schema(description = "The units they work in: at least one") List<Long> unitIds,
            @Schema(description = "A new password, 6 to 64 letters; null keeps it (a new user's, the demonstration's)")
                    String password) {

        public static final JsonCodec<UserFields> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, UserFields value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("login");
                Codecs.STRING.write(out, value.login);
                out.name("profile");
                Profile.CODEC.write(out, value.profile);
                out.name("unitIds");
                Codecs.listOf(Codecs.LONG).write(out, value.unitIds);
                out.name("password");
                Codecs.STRING.write(out, value.password);
                out.endObject();
            }

            @Override
            public UserFields read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String name = null;
                String login = null;
                Profile profile = null;
                List<Long> unitIds = List.of();
                String password = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "name" -> name = Codecs.STRING.read(in);
                    case "login" -> login = Codecs.STRING.read(in);
                    case "profile" -> profile = Profile.CODEC.read(in);
                    case "unitIds" -> unitIds = Codecs.listOf(Codecs.LONG).read(in);
                    case "password" -> password = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new UserFields(name, login, profile, unitIds, password);
            }
        };
    }
}

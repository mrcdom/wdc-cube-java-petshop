package br.com.wdc.petshop.api.user;

import java.util.List;
import java.util.Set;

import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What more than one action of the subject {@code user} uses: who registers users, the profiles, the errors, and what a
 * save writes.
 */
public final class UserStructs {

    /** Who registers and deletes users. */
    public static final Set<String> WRITERS = Set.of("MANAGER");

    /** The profiles. */
    public static final List<String> PROFILES = List.of("MANAGER", "RECEPTIONIST", "VETERINARIAN", "GROOMER",
            "CASHIER");

    private UserStructs() {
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
     * @param profile MANAGER, RECEPTIONIST, VETERINARIAN, GROOMER or CASHIER
     * @param unitIds the units they work in: at least one
     * @param password A new password, 6 to 64 letters; null keeps it (a new user's, the demonstration's)
     */
    @Schema(description = "What a user's save writes")
    public record UserFields(
            @Schema(description = "Their name, 3 to 60 letters") String name,
            @Schema(description = "What they sign in with, 3 to 20 of a-z, 0-9, . _ -: a new user's only")
                    String login,
            @Schema(description = "MANAGER, RECEPTIONIST, VETERINARIAN, GROOMER or CASHIER") String profile,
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
                Codecs.STRING.write(out, value.profile);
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
                String profile = null;
                List<Long> unitIds = List.of();
                String password = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "name" -> name = Codecs.STRING.read(in);
                    case "login" -> login = Codecs.STRING.read(in);
                    case "profile" -> profile = Codecs.STRING.read(in);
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

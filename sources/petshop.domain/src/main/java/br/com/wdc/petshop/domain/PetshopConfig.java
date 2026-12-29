package br.com.wdc.petshop.domain;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;

import br.com.wdc.framework.domain.config.AppConfig;

/**
 * Where the pet shop's server finds everything it uses: an explicit <b>work directory</b>, given by
 * {@code --workdir=<folder>} or the {@value #WORKDIR_ENV} variable. The folder must exist; there is no default relative
 * to the process, so the same binary behaves the same wherever it starts. Its subfolders are fixed:
 *
 * <ul>
 * <li>{@code config/}: {@code application.toml}, {@code application.local.toml} (local overrides, never committed),
 * {@code logback.xml} and {@code jwt.secret} (made at the first start when no secret is configured);</li>
 * <li>{@code data/}: what is kept between runs outside the database;</li>
 * <li>{@code log/}: the log files;</li>
 * <li>{@code temp/}: temporary files;</li>
 * <li>{@code frontend/}: the web client's build, served by the server.</li>
 * </ul>
 *
 * In development the work directory is the repository's {@code work/}. Code reaches the folders through this class,
 * never through a fixed {@code work/...} path.
 */
public final class PetshopConfig {

    /** The argument that gives the work directory: {@code --workdir=<folder>}. */
    public static final String WORKDIR_ARG = "--workdir=";

    /** The environment variable that gives the work directory, when the argument is absent. */
    public static final String WORKDIR_ENV = "PETSHOP_WORKDIR";

    /** The shortest {@code security.jwt.secret} accepted, in UTF-8 bytes: the key of HMAC-SHA256. */
    public static final int MIN_JWT_SECRET_BYTES = 32;

    private static Path workDir;

    private static Path configDir;

    private static Path dataDir;

    private static Path logDir;

    private static Path tempDir;

    private static Path frontendDir;

    private static AppConfig config;

    private static String jwtSecret;

    private PetshopConfig() {
    }

    /**
     * The work directory given by {@code args} ({@value #WORKDIR_ARG}) or, without it, by {@code env}
     * ({@value #WORKDIR_ENV}).
     *
     * @throws IllegalStateException when neither gives one, or the folder does not exist
     */
    public static Path resolveWorkDir(String[] args, Map<String, String> env) {
        String given = null;
        for (var arg : args) {
            if (arg.startsWith(WORKDIR_ARG)) {
                given = arg.substring(WORKDIR_ARG.length());
            }
        }
        if (given == null || given.isBlank()) {
            given = env.get(WORKDIR_ENV);
        }
        if (given == null || given.isBlank()) {
            throw new IllegalStateException("No work directory: start with " + WORKDIR_ARG + "<folder> or set "
                    + WORKDIR_ENV + " (in development, the repository's work/ folder)");
        }
        var dir = Path.of(given)
                .toAbsolutePath()
                .normalize();
        if (!Files.isDirectory(dir)) {
            throw new IllegalStateException("The work directory does not exist: " + dir);
        }
        return dir;
    }

    /** The arguments without {@value #WORKDIR_ARG}: what the host reads itself (the port). */
    public static String[] withoutWorkDir(String[] args) {
        return Arrays.stream(args)
                .filter(arg -> !arg.startsWith(WORKDIR_ARG))
                .toArray(String[]::new);
    }

    /**
     * Gives back {@code secret} when it can protect the tokens and the addresses signed from it: at least
     * {@value #MIN_JWT_SECRET_BYTES} bytes. Otherwise throws, saying how to make one.
     */
    public static String requireJwtSecret(String secret) {
        var howTo = ": set [security] jwt.secret in config/application.local.toml (for example, the output of "
                + "`openssl rand -hex 32`), or remove it and let the server keep its own in config/jwt.secret";
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("security.jwt.secret is not set" + howTo);
        }
        if (secret.getBytes(StandardCharsets.UTF_8).length < MIN_JWT_SECRET_BYTES) {
            throw new IllegalStateException(
                    "security.jwt.secret is shorter than " + MIN_JWT_SECRET_BYTES + " bytes" + howTo);
        }
        return secret;
    }

    /** The configuration loaded from the work directory ({@link Internals#load}). */
    public static AppConfig getConfig() {
        return config;
    }

    public static Path getWorkDir() {
        return workDir;
    }

    public static Path getConfigDir() {
        return configDir;
    }

    public static Path getDataDir() {
        return dataDir;
    }

    public static Path getLogDir() {
        return logDir;
    }

    public static Path getTempDir() {
        return tempDir;
    }

    public static Path getFrontendDir() {
        return frontendDir;
    }

    /** The secret the server signs with: its tokens, the remote sessions, the addresses of files. */
    public static String getJwtSecret() {
        return jwtSecret;
    }

    /** What only the host that starts the application sets. */
    public static final class Internals {

        private Internals() {
        }

        /** Points every folder at the subfolders of {@code dir}, without reading any configuration. */
        public static void setWorkDir(Path dir) {
            PetshopConfig.workDir = dir;
            PetshopConfig.configDir = dir.resolve("config");
            PetshopConfig.dataDir = dir.resolve("data");
            PetshopConfig.logDir = dir.resolve("log");
            PetshopConfig.tempDir = dir.resolve("temp");
            PetshopConfig.frontendDir = dir.resolve("frontend");
        }

        public static void setJwtSecret(String secret) {
            PetshopConfig.jwtSecret = requireJwtSecret(secret);
        }

        /**
         * Loads {@code config/application.toml} of {@code dir} (with {@code application.local.toml} over it) and points
         * every folder at it; {@code data/}, {@code log/} and {@code temp/} are made when missing.
         */
        public static AppConfig load(Path dir) {
            setWorkDir(dir);
            var loaded = AppConfig.load(configDir.resolve("application.toml"));
            try {
                Files.createDirectories(dataDir);
                Files.createDirectories(logDir);
                Files.createDirectories(tempDir);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            PetshopConfig.config = loaded;
            return loaded;
        }
    }
}

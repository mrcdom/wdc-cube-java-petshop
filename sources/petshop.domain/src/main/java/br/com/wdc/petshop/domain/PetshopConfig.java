package br.com.wdc.petshop.domain;

import java.nio.file.Path;

import br.com.wdc.framework.domain.config.AppConfig;
import br.com.wdc.framework.domain.config.WorkDir;

/**
 * Where the pet shop's server finds everything it uses: the framework's work directory ({@link WorkDir}, framework ADR
 * 0161), given by {@code --workdir=<folder>} or the {@value #WORKDIR_ENV} variable. The folder must exist; there is no
 * default relative to the process, so the same binary behaves the same wherever it starts. Its subfolders are the
 * framework's:
 *
 * <ul>
 * <li>{@code config/}: {@code application.toml}, {@code application.local.toml} (local overrides, never committed),
 * {@code logback.xml} and {@code jwt.secret} (made at the first start when no secret is configured);</li>
 * <li>{@code data/}: what is kept between runs outside the database;</li>
 * <li>{@code log/}: the log files;</li>
 * <li>{@code tmp/}: temporary files;</li>
 * <li>{@code deployment/}: the web client's build, served by the server.</li>
 * </ul>
 *
 * In development the work directory is the repository's {@code work/}. Code reaches the folders through this class,
 * never through a fixed {@code work/...} path.
 */
public final class PetshopConfig {

    /** The environment variable that gives the work directory, when the argument is absent. */
    public static final String WORKDIR_ENV = "PETSHOP_WORKDIR";

    private static WorkDir workDir;

    private static AppConfig config;

    private static String jwtSecret;

    private PetshopConfig() {
    }

    /** The configuration loaded from the work directory ({@link Internals#load}). */
    public static AppConfig getConfig() {
        return config;
    }

    public static Path getWorkDir() {
        return workDir.dir();
    }

    public static Path getConfigDir() {
        return workDir.configDir();
    }

    public static Path getDataDir() {
        return workDir.dataDir();
    }

    public static Path getLogDir() {
        return workDir.logDir();
    }

    public static Path getTmpDir() {
        return workDir.tmpDir();
    }

    public static Path getDeploymentDir() {
        return workDir.deploymentDir();
    }

    /** The secret the server signs with: its tokens, the remote sessions, the addresses of files. */
    public static String getJwtSecret() {
        return jwtSecret;
    }

    /** What only the host that starts the application sets. */
    public static final class Internals {

        private Internals() {
        }

        /**
         * The secret the server signs with. Its rule (32 bytes at least, none of the public examples) is the sign-in's
         * ({@code JwtSecretRule}, framework ADR 0160), applied where the host makes it.
         */
        public static void setJwtSecret(String secret) {
            PetshopConfig.jwtSecret = secret;
        }

        /**
         * Loads {@code config/application.toml} of {@code dir} (with {@code application.local.toml} over it) and points
         * every folder at it; {@code data/}, {@code log/} and {@code tmp/} are made when missing.
         */
        public static AppConfig load(WorkDir dir) {
            PetshopConfig.workDir = dir;
            PetshopConfig.config = dir.load();
            return PetshopConfig.config;
        }
    }
}

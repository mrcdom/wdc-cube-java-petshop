package br.com.wdc.petshop.scripts.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;

/**
 * A database made on a PostgreSQL server for one task and dropped at its end: the jOOQ classes are generated from the
 * schema {@link DBCreate} makes in one.
 *
 * <p>
 * The server is {@value #URL_ENV} (an admin JDBC URL without the database), {@value #DEFAULT_SERVER} by default: the
 * development database of {@code compose.yaml}, with {@value #USER_ENV}/{@value #PASSWORD_ENV}.
 * </p>
 */
public final class ScratchDatabase implements AutoCloseable {

    public static final String URL_ENV = "PETSHOP_PG_URL";
    public static final String USER_ENV = "PETSHOP_PG_USER";
    public static final String PASSWORD_ENV = "PETSHOP_PG_PASSWORD";
    public static final String DEFAULT_SERVER = "jdbc:postgresql://127.0.0.1:5433/";

    private final String name;
    private final String server = env(URL_ENV, DEFAULT_SERVER);
    private final String user = env(USER_ENV, "postgres");
    private final String password = env(PASSWORD_ENV, "petshop");

    /** Makes a database named {@code <prefix>_<random>}. */
    // the name is an identifier, which no parameter can bind: the code's prefix and a UUID's hex digits, checked
    @SuppressWarnings("java:S2077")
    public ScratchDatabase(String prefix) throws SQLException {
        if (prefix == null || !prefix.matches("[a-z_][a-z0-9_]{0,20}")) {
            throw new IllegalArgumentException("Not a database prefix: " + prefix);
        }
        this.name = prefix + "_" + UUID.randomUUID()
                .toString()
                .replace("-", "");
        try (var admin = admin(); var statement = admin.createStatement()) {
            statement.execute("CREATE DATABASE " + this.name);
        }
    }

    public String url() {
        return base() + this.name;
    }

    public String user() {
        return this.user;
    }

    public String password() {
        return this.password;
    }

    public Connection connect() throws SQLException {
        return DriverManager.getConnection(url(), this.user, this.password);
    }

    @Override
    // the name the constructor made and checked
    @SuppressWarnings("java:S2077")
    public void close() throws SQLException {
        try (var admin = admin(); var statement = admin.createStatement()) {
            statement.execute("DROP DATABASE IF EXISTS " + this.name + " WITH (FORCE)");
        }
    }

    private String base() {
        return this.server.endsWith("/") ? this.server : this.server + "/";
    }

    private Connection admin() throws SQLException {
        var url = base() + "postgres";
        try {
            return DriverManager.getConnection(url, this.user, this.password);
        } catch (SQLException unreachable) {
            throw new SQLException("No PostgreSQL at " + url + " (docker compose up -d db, or set " + URL_ENV + ")",
                    unreachable);
        }
    }

    private static String env(String name, String fallback) {
        var value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}

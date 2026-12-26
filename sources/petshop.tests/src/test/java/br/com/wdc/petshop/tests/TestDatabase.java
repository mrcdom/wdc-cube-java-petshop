package br.com.wdc.petshop.tests;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;

/**
 * A database of its own for a test, made on the PostgreSQL server the tests use and dropped at the end: no test sees
 * another's data, nor the development database.
 *
 * <p>
 * The server is {@value #URL_ENV} (an admin JDBC URL, without the database), {@value #DEFAULT_SERVER} by default: the
 * compose database ({@code docker compose up -d db}), with {@value #USER_ENV}/{@value #PASSWORD_ENV}.
 * </p>
 */
final class TestDatabase implements AutoCloseable {

    static final String URL_ENV = "PETSHOP_TEST_PG_URL";
    static final String USER_ENV = "PETSHOP_TEST_PG_USER";
    static final String PASSWORD_ENV = "PETSHOP_TEST_PG_PASSWORD";
    static final String DEFAULT_SERVER = "jdbc:postgresql://127.0.0.1:5433/";

    final String name = "petshop_test_" + UUID.randomUUID()
            .toString()
            .replace("-", "");

    final String server = env(URL_ENV, DEFAULT_SERVER);
    final String user = env(USER_ENV, "postgres");
    final String password = env(PASSWORD_ENV, "petshop");

    TestDatabase() throws SQLException {
        try (var admin = admin()) {
            admin.createStatement()
                    .execute("CREATE DATABASE " + this.name);
        }
    }

    /** The JDBC URL of this test's database. */
    String url() {
        return (this.server.endsWith("/") ? this.server : this.server + "/") + this.name;
    }

    Connection connect() throws SQLException {
        return DriverManager.getConnection(url(), this.user, this.password);
    }

    @Override
    public void close() throws SQLException {
        try (var admin = admin()) {
            admin.createStatement()
                    .execute("DROP DATABASE IF EXISTS " + this.name + " WITH (FORCE)");
        }
    }

    private Connection admin() throws SQLException {
        var url = (this.server.endsWith("/") ? this.server : this.server + "/") + "postgres";
        try {
            return DriverManager.getConnection(url, this.user, this.password);
        } catch (SQLException unreachable) {
            throw new SQLException("The tests need PostgreSQL at " + url + " (docker compose up -d db, or set "
                    + URL_ENV + ")", unreachable);
        }
    }

    private static String env(String name, String fallback) {
        var value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}

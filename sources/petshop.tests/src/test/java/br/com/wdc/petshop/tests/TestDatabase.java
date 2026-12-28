package br.com.wdc.petshop.tests;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;

/**
 * A database of its own for a test, made on the run's PostgreSQL server ({@link TestPostgres}) and dropped at the end:
 * no test sees another's data, nor the development database. By default a copy of the run's template, with the schema
 * and the demonstration's data; {@link #empty()} for one with nothing.
 */
final class TestDatabase implements AutoCloseable {

    final String name = "petshop_test_" + UUID.randomUUID()
            .toString()
            .replace("-", "");

    private final TestPostgres postgres = TestPostgres.get();

    final String user = this.postgres.user;

    final String password = this.postgres.password;

    /** With the schema and the demonstration's data. */
    TestDatabase() throws SQLException {
        this(true);
    }

    private TestDatabase(boolean seeded) throws SQLException {
        var from = seeded ? " TEMPLATE " + this.postgres.template() : "";
        try (var admin = this.postgres.admin()) {
            admin.createStatement()
                    .execute("CREATE DATABASE " + this.name + from);
        }
    }

    /** With nothing in it: what makes the schema starts from here. */
    static TestDatabase empty() throws SQLException {
        return new TestDatabase(false);
    }

    /** The JDBC URL of this test's database. */
    String url() {
        return this.postgres.server + this.name;
    }

    Connection connect() throws SQLException {
        return DriverManager.getConnection(url(), this.user, this.password);
    }

    @Override
    public void close() throws SQLException {
        try (var admin = this.postgres.admin()) {
            admin.createStatement()
                    .execute("DROP DATABASE IF EXISTS " + this.name + " WITH (FORCE)");
        }
    }
}

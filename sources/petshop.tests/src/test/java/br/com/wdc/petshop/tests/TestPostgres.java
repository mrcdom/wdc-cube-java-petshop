package br.com.wdc.petshop.tests;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;

import br.com.wdc.petshop.scripts.database.DBCreate;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

/**
 * The PostgreSQL server the tests make their databases on, one for the whole run: an embedded one (the binaries of
 * {@code io.zonky.test}, the compose's version), started on a free port on the first use and stopped when the run ends;
 * or, when {@value #URL_ENV} names one (an admin JDBC URL, without the database), that one, with {@value #USER_ENV} and
 * {@value #PASSWORD_ENV}.
 *
 * <p>
 * The demonstration's data is made once a run, in a template ({@link #template()}): each test's database is a copy of
 * it, which PostgreSQL makes in a moment. The template is the run's own, dropped at its end, so it never outlives a
 * change of the seed or of the migrations.
 * </p>
 */
final class TestPostgres {

    static final String URL_ENV = "PETSHOP_TEST_PG_URL";
    static final String USER_ENV = "PETSHOP_TEST_PG_USER";
    static final String PASSWORD_ENV = "PETSHOP_TEST_PG_PASSWORD";

    private static TestPostgres running;

    /** The server's JDBC URL, without the database: {@code jdbc:postgresql://host:port/}. */
    final String server;

    final String user;

    final String password;

    private final EmbeddedPostgres embedded;

    private String template;

    private TestPostgres(String server, String user, String password, EmbeddedPostgres embedded) {
        this.server = server.endsWith("/") ? server : server + "/";
        this.user = user;
        this.password = password;
        this.embedded = embedded;
    }

    /** The run's server, started on the first use. */
    static synchronized TestPostgres get() {
        if (running == null) {
            running = start();
            var server = running;
            Runtime.getRuntime()
                    .addShutdownHook(new Thread(server::stop, "petshop-test-postgres"));
        }
        return running;
    }

    private static TestPostgres start() {
        var url = System.getenv(URL_ENV);
        if (url != null && !url.isBlank()) {
            return new TestPostgres(url, env(USER_ENV, "postgres"), env(PASSWORD_ENV, "petshop"), null);
        }
        try {
            // prepared transactions allowed: the suite may run on JTA's transactions (TestServer)
            var embedded = EmbeddedPostgres.builder()
                    .setServerConfig("max_prepared_transactions", "64")
                    .start();
            return new TestPostgres("jdbc:postgresql://localhost:" + embedded.getPort() + "/", "postgres", "postgres",
                    embedded);
        } catch (IOException failed) {
            throw new IllegalStateException("The embedded PostgreSQL did not start (or set " + URL_ENV + ")", failed);
        }
    }

    /** A connection to the server's {@code postgres} database, to make and drop the others. */
    Connection admin() throws SQLException {
        try {
            return DriverManager.getConnection(this.server + "postgres", this.user, this.password);
        } catch (SQLException unreachable) {
            throw new SQLException("The tests need PostgreSQL at " + this.server + " (unset " + URL_ENV
                    + " for the embedded one)", unreachable);
        }
    }

    /** The template with the schema and the demonstration's data, made on the first call. */
    synchronized String template() throws SQLException {
        if (this.template == null) {
            var name = "petshop_template_" + UUID.randomUUID()
                    .toString()
                    .replace("-", "");
            try (var admin = admin()) {
                admin.createStatement()
                        .execute("CREATE DATABASE " + name);
            }
            try (var connection = DriverManager.getConnection(this.server + name, this.user, this.password)) {
                new DBCreate().withConnection(connection)
                        .run();
            }
            this.template = name;
        }
        return this.template;
    }

    private void stop() {
        try {
            if (this.template != null) {
                try (var admin = admin()) {
                    admin.createStatement()
                            .execute("DROP DATABASE IF EXISTS " + this.template + " WITH (FORCE)");
                }
            }
        } catch (SQLException _) {
            // the run ends: an embedded server goes with its data, an external one keeps a template to drop by hand
        } finally {
            if (this.embedded != null) {
                try {
                    this.embedded.close();
                } catch (IOException _) {
                    // its data directory is a temporary one
                }
            }
        }
    }

    private static String env(String name, String fallback) {
        var value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}

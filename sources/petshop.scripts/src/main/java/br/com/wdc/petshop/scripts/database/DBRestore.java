package br.com.wdc.petshop.scripts.database;

import java.sql.Connection;
import java.sql.SQLException;

import br.com.wdc.framework.commons.log.Log;

/**
 * Takes the pet shop's database back to the demonstration's data: everything in its schema goes (the data, the
 * sessions, what the sign-in keeps), then {@link DBCreate} makes the schema again and seeds it, for today.
 *
 * <p>
 * It is the server's operation, never a screen's (pet shop D54): every user's data goes. The server is stopped while
 * it runs ({@code work/bin/restore-data.sh}); the signed-in users sign in again.
 * </p>
 */
public final class DBRestore {

    private static final Log LOG = Log.getLogger(DBRestore.class);

    private Connection connection;

    private String schema = "public";

    /** The connection the database is restored over: the caller opens and closes it. */
    public DBRestore withConnection(Connection connection) {
        this.connection = connection;
        return this;
    }

    /** The schema the pet shop lives in: {@code public} by default. */
    public DBRestore withSchema(String schema) {
        if (schema == null || !schema.matches("[a-z_][a-z0-9_]{0,62}")) {
            throw new IllegalArgumentException("Not a schema name: " + schema);
        }
        this.schema = schema;
        return this;
    }

    // the schema is an identifier, which no parameter can bind, checked by withSchema
    @SuppressWarnings("java:S2077")
    public void run() throws SQLException {
        if (this.connection == null) {
            throw new IllegalStateException("DBRestore needs a connection (withConnection)");
        }
        var started = System.currentTimeMillis();
        var autoCommit = this.connection.getAutoCommit();
        this.connection.setAutoCommit(false);
        var committed = false;
        try (var statement = this.connection.createStatement()) {
            statement.execute("DROP SCHEMA IF EXISTS " + this.schema + " CASCADE");
            statement.execute("CREATE SCHEMA " + this.schema);
            this.connection.commit();
            committed = true;
        } finally {
            // whatever stopped it, the schema stays as it was (giving autocommit back would commit a dropped one)
            if (!committed) {
                this.connection.rollback();
            }
            this.connection.setAutoCommit(autoCommit);
        }
        new DBCreate().withConnection(this.connection)
                .run();
        LOG.info("The demonstration's data is back, in {} ms", System.currentTimeMillis() - started);
    }
}

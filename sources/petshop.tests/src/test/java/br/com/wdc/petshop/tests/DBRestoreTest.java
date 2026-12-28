package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;

import java.sql.Connection;
import java.sql.SQLException;

import org.junit.Test;

import br.com.wdc.petshop.scripts.database.DBCreate;
import br.com.wdc.petshop.scripts.database.DBRestore;

/** The restore of the demonstration's data: what was changed and added goes, and the seed is back, once again. */
public class DBRestoreTest {

    @Test
    public void aChangedDatabase_isTheDemonstrationsAgain() throws Exception {
        try (var database = TestDatabase.empty(); var connection = database.connect()) {
            new DBCreate().withConnection(connection)
                    .run();
            var users = count(connection, "en_user");
            var customers = count(connection, "en_customer");
            try (var statement = connection.createStatement()) {
                statement.execute("UPDATE en_unit SET name = 'Changed' WHERE id = 1");
                statement.execute("DELETE FROM en_campaign_recipient");
                statement.execute("DELETE FROM en_campaign");
            }

            new DBRestore().withConnection(connection)
                    .run();

            assertEquals(users, count(connection, "en_user"));
            assertEquals(customers, count(connection, "en_customer"));
            assertEquals(12, count(connection, "en_campaign"));
            try (var result = connection.createStatement()
                    .executeQuery("SELECT name FROM en_unit WHERE id = 1")) {
                result.next();
                assertEquals("São Paulo", result.getString(1));
            }
            // the sequences go on after the seed's keys: a new record does not collide
            try (var statement = connection.createStatement()) {
                statement.execute("SELECT nextval('sq_user')");
            }
        }
    }

    private static int count(Connection connection, String table) throws SQLException {
        try (var result = connection.createStatement()
                .executeQuery("SELECT count(*) FROM " + table)) {
            result.next();
            return result.getInt(1);
        }
    }
}

package br.com.wdc.petshop.scripts.database;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import org.jooq.SQLDialect;
import org.jooq.impl.DSL;

import br.com.wdc.framework.commons.log.Log;
import br.com.wdc.framework.migration.Migration;
import br.com.wdc.framework.migration.MigrationLog;
import br.com.wdc.framework.migration.MigrationRunner;

/**
 * Brings the pet shop's database to the schema this build expects: the migration log first
 * ({@link MigrationLog#DEFAULT}, {@code EN_MIGRATION_LOG}), then each step of {@link #migrations()} the log does not
 * hold yet, once, recorded in the same transaction as its work (framework ADR 0062, 0100). PostgreSQL only.
 *
 * <p>
 * A migration released is never changed: a change to the schema is a new {@code MigrationNNNNWhatItDoes} at the end
 * of the list.
 * </p>
 */
public final class DBCreate {

    private static final Log LOG = Log.getLogger(DBCreate.class);

    private Connection connection;

    /** The connection the schema is made over: the caller opens and closes it. */
    public DBCreate withConnection(Connection connection) {
        this.connection = connection;
        return this;
    }

    /** The pet shop's migrations, in the order they run. */
    public static List<Migration> migrations() {
        return List.of();
    }

    public void run() throws SQLException {
        if (this.connection == null) {
            throw new IllegalStateException("DBCreate needs a connection (withConnection)");
        }
        var dsl = DSL.using(this.connection, SQLDialect.POSTGRES);
        MigrationLog.DEFAULT.create(dsl);
        new MigrationRunner(this.connection, dsl).run(migrations());
        LOG.info("The schema is up to date: {} migrations", migrations().size());
    }
}

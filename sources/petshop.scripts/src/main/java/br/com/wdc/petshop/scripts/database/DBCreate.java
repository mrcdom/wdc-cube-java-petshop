package br.com.wdc.petshop.scripts.database;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;

import br.com.wdc.framework.auth.AuthTables;
import br.com.wdc.framework.commons.log.Log;
import br.com.wdc.framework.jooq.FoldedText;
import br.com.wdc.framework.migration.Migration;
import br.com.wdc.framework.migration.MigrationLog;
import br.com.wdc.framework.migration.MigrationRunner;

/**
 * Brings the pet shop's database to the schema this build expects: the migration log first
 * ({@link MigrationLog#DEFAULT}, {@code EN_MIGRATION_LOG}), then each step of {@link #migrations()} the log does not
 * hold yet, once, recorded in the same transaction as its work (framework ADR 0062, 0100). PostgreSQL only.
 * The framework's sign-in tables follow the baseline ({@link AuthTables}, framework ADR 0105).
 *
 * <p>
 * An empty database (no user) then gets the demonstration's data ({@link Seed}), unless {@link #withoutSeed()}.
 * </p>
 *
 * <p>
 * A migration released is never changed: a change to the schema is a new {@code MigrationNNNNWhatItDoes} at the end
 * of the list.
 * </p>
 */
public final class DBCreate {

    private static final Log LOG = Log.getLogger(DBCreate.class);

    private Connection connection;

    private boolean seed = true;

    /** The connection the schema is made over: the caller opens and closes it. */
    public DBCreate withConnection(Connection connection) {
        this.connection = connection;
        return this;
    }

    /** The schema alone, without the demonstration's data even on an empty database (the jOOQ generator). */
    public DBCreate withoutSeed() {
        this.seed = false;
        return this;
    }

    /** What the sign-in keeps, the framework's: {@code EN_*}, with foreign keys to {@code EN_USER(ID)}. */
    public static final AuthTables AUTH_TABLES = AuthTables.DEFAULT;

    /** The pet shop's migrations, in the order they run. */
    public static List<Migration> migrations(DSLContext dsl) {
        return List.of(
                new Migration0001Baseline(dsl),
                AUTH_TABLES.migration(dsl),
                new Migration0002Taxonomy(dsl),
                // the folded texts' functions, before the indexes of the next migrations
                FoldedText.migration(dsl),
                new Migration0003People(dsl),
                new Migration0004Schedule(dsl),
                new Migration0005Catalog(dsl),
                new Migration0006Orders(dsl),
                new Migration0007Sales(dsl),
                new Migration0008Campaigns(dsl),
                new Migration0009Files(dsl),
                new Migration0010Collations(dsl),
                new Migration0011CampaignAudience(dsl));
    }

    public void run() throws SQLException {
        if (this.connection == null) {
            throw new IllegalStateException("DBCreate needs a connection (withConnection)");
        }
        var dsl = DSL.using(this.connection, SQLDialect.POSTGRES);
        MigrationLog.DEFAULT.create(dsl);
        var migrations = migrations(dsl);
        new MigrationRunner(this.connection, dsl).run(migrations);
        LOG.info("The schema is up to date: {} migrations", migrations.size());
        if (this.seed && dsl.fetchCount(DSL.table(DSL.name("en_user"))) == 0) {
            // an empty database gets the demonstration's data, in one transaction
            var autoCommit = this.connection.getAutoCommit();
            this.connection.setAutoCommit(false);
            var committed = false;
            try {
                Seed.run(this.connection);
                this.connection.commit();
                committed = true;
                // the planner's statistics of what was just written: without them, until the autovacuum comes, a
                // query over the seeded tables plans as over empty ones (a customer's situation, a few seconds)
                try (var statement = this.connection.createStatement()) {
                    statement.execute("ANALYZE");
                }
            } finally {
                // whatever stopped the seed, nothing of it stays (giving autocommit back would commit it)
                if (!committed) {
                    this.connection.rollback();
                }
                this.connection.setAutoCommit(autoCommit);
            }
        }
    }
}

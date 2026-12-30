package br.com.wdc.petshop.backend.supports;

import java.sql.SQLException;
import java.time.Duration;

import org.postgresql.ds.PGSimpleDataSource;
import org.postgresql.xa.PGXADataSource;

import com.arjuna.ats.jta.common.jtaPropertyManager;

import br.com.wdc.framework.commons.log.Log;
import br.com.wdc.framework.commons.util.Defer;
import br.com.wdc.framework.domain.config.AppConfig;
import br.com.wdc.framework.persistence.transaction.JtaTransactionManager;

import io.agroal.api.AgroalDataSource;
import io.agroal.api.configuration.AgroalConnectionPoolConfiguration.ConnectionValidator;
import io.agroal.api.configuration.AgroalConnectionPoolConfiguration.ExceptionSorter;
import io.agroal.api.configuration.supplier.AgroalConnectionFactoryConfigurationSupplier;
import io.agroal.api.configuration.supplier.AgroalConnectionPoolConfigurationSupplier;
import io.agroal.api.configuration.supplier.AgroalDataSourceConfigurationSupplier;
import io.agroal.api.security.NamePrincipal;
import io.agroal.api.security.SimplePassword;
import io.agroal.narayana.NarayanaTransactionIntegration;

/**
 * The server's connection pool (Agroal) over PostgreSQL, from {@code [database]} of the configuration: {@code url},
 * {@code username}, {@code password} and {@code pool.*}. The pet shop runs on PostgreSQL only. With JTA's transactions
 * ({@link JtaSupport}, started before), the pool takes PostgreSQL's XA driver and enlists each connection in Narayana's
 * transaction; the server must then allow prepared transactions ({@code max_prepared_transactions} above 0), which the
 * pool checks as it opens.
 *
 * <p>
 * Idle connections are validated after a minute and recycled by age, and an error PostgreSQL calls fatal discards the
 * connection: a socket a firewall dropped is never lent again.
 * </p>
 */
public final class DataSourceSupport {

    private static final Log LOG = Log.getLogger(DataSourceSupport.class);

    private DataSourceSupport() {
    }

    /**
     * Opens the pool; {@code cleanUp} closes it.
     *
     * @throws IllegalStateException when {@code database.url} is missing, or is not PostgreSQL's
     */
    public static AgroalDataSource open(AppConfig config, Defer cleanUp) throws SQLException {
        var url = config.get("database.url");
        if (url == null || url.isBlank()) {
            throw new IllegalStateException("database.url is not set: the pet shop needs a PostgreSQL database, "
                    + "for example jdbc:postgresql://127.0.0.1:5433/petshop (docker compose up -d db)");
        }
        if (!url.startsWith("jdbc:postgresql:")) {
            throw new IllegalStateException(
                    "database.url is not PostgreSQL's, and the pet shop runs on it only: " + url);
        }
        var maxSize = config.getInt("database.pool.maxSize", 20);
        var minIdle = config.getInt("database.pool.minIdle", 2);
        var jta = JtaTransactionManager.BEAN.get() != null;

        var factory = new AgroalConnectionFactoryConfigurationSupplier()
                .credential(new NamePrincipal(config.get("database.username", "postgres")))
                .credential(new SimplePassword(config.get("database.password", "")));
        if (jta) {
            // an XA data source takes its URL as a bean property
            factory.connectionProviderClass(PGXADataSource.class)
                    .jdbcProperty("url", url);
        } else {
            factory.connectionProviderClass(PGSimpleDataSource.class)
                    .jdbcUrl(url);
        }
        var pool = new AgroalConnectionPoolConfigurationSupplier()
                .maxSize(maxSize)
                .minSize(minIdle)
                .initialSize(minIdle)
                .acquisitionTimeout(Duration.ofSeconds(config.getInt("database.pool.connectionTimeoutSeconds", 30)))
                .connectionValidator(ConnectionValidator.defaultValidator())
                .idleValidationTimeout(Duration.ofSeconds(60))
                .reapTimeout(Duration.ofMinutes(10))
                .maxLifetime(Duration.ofMinutes(config.getInt("database.pool.maxLifetimeMinutes", 30)))
                .leakTimeout(Duration.ofSeconds(config.getInt("database.pool.leakTimeoutSeconds", 300)))
                // the connection is gone (08xxx) or the server is shutting down (57P01..57P03)
                .exceptionSorter((ExceptionSorter) se -> se.getSQLState() != null && (se.getSQLState()
                        .startsWith("08")
                        || se.getSQLState()
                                .startsWith("57P0")))
                .connectionFactoryConfiguration(factory);
        if (jta) {
            pool.transactionIntegration(new NarayanaTransactionIntegration(JtaTransactionManager.get(),
                    jtaPropertyManager.getJTAEnvironmentBean()
                            .getTransactionSynchronizationRegistry()));
        }

        var dataSource = AgroalDataSource.from(new AgroalDataSourceConfigurationSupplier()
                .connectionPoolConfiguration(pool));
        cleanUp.push(dataSource::close);
        if (jta) {
            requirePreparedTransactions(dataSource);
        }
        LOG.info("Connection pool over {} (maxSize={}, minIdle={}, jta={})", url, maxSize, minIdle, jta);
        return dataSource;
    }

    /** The server allows prepared transactions, which an XA commit in two phases needs. */
    private static void requirePreparedTransactions(AgroalDataSource dataSource) throws SQLException {
        try (var connection = dataSource.getConnection();
                var statement = connection.createStatement();
                var result = statement.executeQuery("SHOW max_prepared_transactions")) {
            var allowed = result.next() ? Integer.parseInt(result.getString(1)) : 0;
            if (allowed <= 0) {
                throw new IllegalStateException("database.transaction is \"jta\", but PostgreSQL allows no prepared "
                        + "transaction: set max_prepared_transactions above 0 on the server (compose.yaml does)");
            }
        }
    }
}

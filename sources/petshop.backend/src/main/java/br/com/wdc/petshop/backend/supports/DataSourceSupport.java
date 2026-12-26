package br.com.wdc.petshop.backend.supports;

import java.sql.SQLException;
import java.time.Duration;

import br.com.wdc.framework.commons.log.Log;
import br.com.wdc.framework.commons.util.Defer;
import br.com.wdc.framework.domain.config.AppConfig;

import io.agroal.api.AgroalDataSource;
import io.agroal.api.configuration.AgroalConnectionPoolConfiguration.ConnectionValidator;
import io.agroal.api.configuration.AgroalConnectionPoolConfiguration.ExceptionSorter;
import io.agroal.api.configuration.supplier.AgroalConnectionFactoryConfigurationSupplier;
import io.agroal.api.configuration.supplier.AgroalConnectionPoolConfigurationSupplier;
import io.agroal.api.configuration.supplier.AgroalDataSourceConfigurationSupplier;
import io.agroal.api.security.NamePrincipal;
import io.agroal.api.security.SimplePassword;

/**
 * The server's connection pool (Agroal) over PostgreSQL, from {@code [database]} of the configuration:
 * {@code url}, {@code username}, {@code password} and {@code pool.*}. The pet shop runs on PostgreSQL only.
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
            throw new IllegalStateException("database.url is not PostgreSQL's, and the pet shop runs on it only: " + url);
        }
        var maxSize = config.getInt("database.pool.maxSize", 20);
        var minIdle = config.getInt("database.pool.minIdle", 2);

        var factory = new AgroalConnectionFactoryConfigurationSupplier()
                .connectionProviderClass(org.postgresql.ds.PGSimpleDataSource.class)
                .jdbcUrl(url)
                .credential(new NamePrincipal(config.get("database.username", "postgres")))
                .credential(new SimplePassword(config.get("database.password", "")));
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
                .exceptionSorter(new ExceptionSorter() {
                    @Override
                    public boolean isFatal(SQLException se) {
                        // the connection is gone (08xxx) or the server is shutting down (57P01..57P03)
                        var state = se.getSQLState();
                        return state != null && (state.startsWith("08") || state.startsWith("57P0"));
                    }
                })
                .connectionFactoryConfiguration(factory);

        var dataSource = AgroalDataSource.from(new AgroalDataSourceConfigurationSupplier()
                .connectionPoolConfiguration(pool));
        cleanUp.push(dataSource::close);
        LOG.info("Connection pool over {} (maxSize={}, minIdle={})", url, maxSize, minIdle);
        return dataSource;
    }
}

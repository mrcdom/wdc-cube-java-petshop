package br.com.wdc.petshop.backend;

import java.util.LinkedHashMap;
import java.util.Map;

import javax.sql.DataSource;

import io.javalin.config.JavalinConfig;
import io.javalin.http.Context;

/**
 * The health checks, open, for load balancers and orchestrators:
 *
 * <ul>
 * <li>{@code GET /health/live} (also {@code /health}): the process answers;</li>
 * <li>{@code GET /health/ready}: the database answers too; {@code 503} when it does not, so the instance is taken out
 * of rotation until it comes back.</li>
 * </ul>
 */
final class Health {

    /** How long the database has to answer the check, in seconds. */
    private static final int CHECK_SECONDS = 2;

    private final DataSource dataSource;

    Health(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    void configure(JavalinConfig config) {
        config.routes.get("/health", this::live);
        config.routes.get("/health/live", this::live);
        config.routes.get("/health/ready", this::ready);
    }

    private void live(Context ctx) {
        ctx.json(Map.of("status", "UP"));
    }

    private void ready(Context ctx) {
        var database = databaseAnswers();
        var body = new LinkedHashMap<String, Object>();
        body.put("status", database ? "UP" : "DOWN");
        body.put("checks", Map.of("database", database ? "UP" : "DOWN"));
        ctx.status(database ? 200 : 503);
        ctx.json(body);
    }

    private boolean databaseAnswers() {
        try (var connection = this.dataSource.getConnection()) {
            return connection.isValid(CHECK_SECONDS);
        } catch (Exception unreachable) {
            return false;
        }
    }
}

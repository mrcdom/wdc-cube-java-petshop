package br.com.wdc.petshop.scripts.database;

import java.util.List;

import org.jooq.DSLContext;

import br.com.wdc.framework.domain.security.LoginKey;
import br.com.wdc.framework.migration.Migration;

/**
 * The pet shop's first schema: the units and the staff, with the units each member works in. What the sign-in keeps
 * (sessions, challenges, failures, persistent sign-ins) is the framework's, made by the next migration
 * ({@code AuthTables}), whose foreign keys need {@code EN_USER}.
 */
public final class Migration0001Baseline implements Migration {

    private final DSLContext dsl;

    public Migration0001Baseline(DSLContext dsl) {
        this.dsl = dsl;
    }

    @Override
    public List<Step> steps() {
        return List.of(
                Migration.step("step01_units", this::units),
                Migration.step("step02_users", this::users),
                Migration.step("step03_userUnits", this::userUnits));
    }

    private void units() {
        this.dsl.execute("CREATE SEQUENCE IF NOT EXISTS SQ_UNIT START WITH 1 INCREMENT BY 1");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_UNIT (
                    ID BIGINT NOT NULL,
                    NAME VARCHAR(100) NOT NULL,
                    CITY VARCHAR(100) NOT NULL,
                    STATE CHAR(2) NOT NULL,
                    LATITUDE DOUBLE PRECISION,
                    LONGITUDE DOUBLE PRECISION,
                    MONTHLY_GOAL BIGINT NOT NULL DEFAULT 0,
                    CONSTRAINT PK_UNIT PRIMARY KEY (ID)
                )""");
    }

    private void users() {
        this.dsl.execute("CREATE SEQUENCE IF NOT EXISTS SQ_USER START WITH 1 INCREMENT BY 1");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_USER (
                    ID BIGINT NOT NULL,
                    LOGIN VARCHAR(%d) NOT NULL,
                    LOGIN_KEY VARCHAR(%d) NOT NULL,
                    NAME VARCHAR(200) NOT NULL,
                    PASSWORD VARCHAR(512) NOT NULL,
                    PROFILE VARCHAR(20) NOT NULL,
                    CONSTRAINT PK_USER PRIMARY KEY (ID),
                    CONSTRAINT UK_USER_LOGIN_KEY UNIQUE (LOGIN_KEY)
                )""".formatted(LoginKey.MAX_LENGTH, LoginKey.COLUMN_WIDTH));
    }

    private void userUnits() {
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_USER_UNIT (
                    USER_ID BIGINT NOT NULL,
                    POSITION INT NOT NULL,
                    UNIT_ID BIGINT NOT NULL,
                    CONSTRAINT PK_USER_UNIT PRIMARY KEY (USER_ID, POSITION),
                    CONSTRAINT FK_USER_UNIT_USER FOREIGN KEY (USER_ID) REFERENCES EN_USER (ID) ON DELETE CASCADE,
                    CONSTRAINT FK_USER_UNIT_UNIT FOREIGN KEY (UNIT_ID) REFERENCES EN_UNIT (ID)
                )""");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_USER_UNIT_UNIT ON EN_USER_UNIT (UNIT_ID)");
    }
}

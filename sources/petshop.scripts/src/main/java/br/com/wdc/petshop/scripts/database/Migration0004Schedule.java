package br.com.wdc.petshop.scripts.database;

import java.util.List;

import org.jooq.DSLContext;

import br.com.wdc.framework.migration.Migration;

/**
 * The schedule: the units' opening hours and holidays (child tables of the unit, pet shop D27 and D28), the services
 * with a price per size, and the visits with their services and their timeline. A visit's service and an event's user
 * have no foreign key: the repository keeps a used service; a user may be deleted.
 */
public final class Migration0004Schedule implements Migration {

    private final DSLContext dsl;

    public Migration0004Schedule(DSLContext dsl) {
        this.dsl = dsl;
    }

    @Override
    public List<Step> steps() {
        return List.of(
                Migration.step("step01_unitHours", this::unitHours),
                Migration.step("step02_services", this::services),
                Migration.step("step03_visits", this::visits));
    }

    /** One row per open weekday (0 is Sunday), and one per holiday. */
    private void unitHours() {
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_UNIT_HOURS (
                    UNIT_ID BIGINT NOT NULL,
                    WEEKDAY INT NOT NULL,
                    OPENS_AT TIME(0) NOT NULL,
                    CLOSES_AT TIME(0) NOT NULL,
                    CONSTRAINT PK_UNIT_HOURS PRIMARY KEY (UNIT_ID, WEEKDAY),
                    CONSTRAINT FK_UNIT_HOURS_UNIT FOREIGN KEY (UNIT_ID) REFERENCES EN_UNIT (ID),
                    CONSTRAINT CK_UNIT_HOURS_WEEKDAY CHECK (WEEKDAY BETWEEN 0 AND 6)
                )""");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_UNIT_HOLIDAY (
                    UNIT_ID BIGINT NOT NULL,
                    DAY DATE NOT NULL,
                    CONSTRAINT PK_UNIT_HOLIDAY PRIMARY KEY (UNIT_ID, DAY),
                    CONSTRAINT FK_UNIT_HOLIDAY_UNIT FOREIGN KEY (UNIT_ID) REFERENCES EN_UNIT (ID)
                )""");
    }

    private void services() {
        this.dsl.execute("CREATE SEQUENCE IF NOT EXISTS SQ_SERVICE START WITH 1 INCREMENT BY 1");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_SERVICE (
                    ID BIGINT NOT NULL,
                    CATEGORY VARCHAR(20) NOT NULL,
                    NAME VARCHAR(100) NOT NULL,
                    NAME_PT VARCHAR(100),
                    NAME_IT VARCHAR(100),
                    MINUTES INT NOT NULL,
                    COLOR VARCHAR(7) NOT NULL,
                    CONSTRAINT PK_SERVICE PRIMARY KEY (ID)
                )""");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_SERVICE_PRICE (
                    SERVICE_ID BIGINT NOT NULL,
                    SIZE VARCHAR(2) NOT NULL,
                    CENTS INT NOT NULL,
                    CONSTRAINT PK_SERVICE_PRICE PRIMARY KEY (SERVICE_ID, SIZE),
                    CONSTRAINT FK_SERVICE_PRICE_SERVICE FOREIGN KEY (SERVICE_ID) REFERENCES EN_SERVICE (ID)
                )""");
    }

    private void visits() {
        this.dsl.execute("CREATE SEQUENCE IF NOT EXISTS SQ_VISIT START WITH 1 INCREMENT BY 1");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_VISIT (
                    ID BIGINT NOT NULL,
                    UNIT_ID BIGINT NOT NULL,
                    PET_ID BIGINT NOT NULL,
                    PROFESSIONAL_ID BIGINT NOT NULL,
                    STARTS_AT TIMESTAMP(0) NOT NULL,
                    ENDS_AT TIMESTAMP(0) NOT NULL,
                    STATUS VARCHAR(20) NOT NULL,
                    NOTES VARCHAR(500) NOT NULL,
                    NOTES_PT VARCHAR(500),
                    NOTES_IT VARCHAR(500),
                    CONSTRAINT PK_VISIT PRIMARY KEY (ID),
                    CONSTRAINT FK_VISIT_UNIT FOREIGN KEY (UNIT_ID) REFERENCES EN_UNIT (ID),
                    CONSTRAINT FK_VISIT_PET FOREIGN KEY (PET_ID) REFERENCES EN_PET (ID)
                )""");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_VISIT_UNIT_START ON EN_VISIT (UNIT_ID, STARTS_AT)");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_VISIT_PET ON EN_VISIT (PET_ID)");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_VISIT_PROFESSIONAL ON EN_VISIT (PROFESSIONAL_ID, STARTS_AT)");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_VISIT_SERVICE (
                    VISIT_ID BIGINT NOT NULL,
                    POSITION INT NOT NULL,
                    SERVICE_ID BIGINT NOT NULL,
                    CONSTRAINT PK_VISIT_SERVICE PRIMARY KEY (VISIT_ID, POSITION),
                    CONSTRAINT FK_VISIT_SERVICE_VISIT FOREIGN KEY (VISIT_ID) REFERENCES EN_VISIT (ID)
                )""");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_VISIT_SERVICE_SERVICE ON EN_VISIT_SERVICE (SERVICE_ID)");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_VISIT_EVENT (
                    VISIT_ID BIGINT NOT NULL,
                    POSITION INT NOT NULL,
                    HAPPENED_AT TIMESTAMP(0) NOT NULL,
                    STATUS VARCHAR(20) NOT NULL,
                    USER_ID BIGINT NOT NULL,
                    NOTE VARCHAR(500) NOT NULL,
                    NOTE_PT VARCHAR(500),
                    NOTE_IT VARCHAR(500),
                    CONSTRAINT PK_VISIT_EVENT PRIMARY KEY (VISIT_ID, POSITION),
                    CONSTRAINT FK_VISIT_EVENT_VISIT FOREIGN KEY (VISIT_ID) REFERENCES EN_VISIT (ID)
                )""");
    }
}

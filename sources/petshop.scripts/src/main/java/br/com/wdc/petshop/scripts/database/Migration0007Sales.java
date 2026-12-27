package br.com.wdc.petshop.scripts.database;

import java.util.List;

import org.jooq.DSLContext;

import br.com.wdc.framework.migration.Migration;

/**
 * The cash registers (one per unit and day) with their movements, and the sales with their items and payments. A
 * sale's seller and an item's product or service have no foreign key: a user or a product may be deleted, and the
 * sales stay.
 */
public final class Migration0007Sales implements Migration {

    private final DSLContext dsl;

    public Migration0007Sales(DSLContext dsl) {
        this.dsl = dsl;
    }

    @Override
    public List<Step> steps() {
        return List.of(
                Migration.step("step01_cashRegisters", this::cashRegisters),
                Migration.step("step02_sales", this::sales));
    }

    /** A movement's note is translated. */
    private void cashRegisters() {
        this.dsl.execute("CREATE SEQUENCE IF NOT EXISTS SQ_CASH_REGISTER START WITH 1 INCREMENT BY 1");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_CASH_REGISTER (
                    ID BIGINT NOT NULL,
                    UNIT_ID BIGINT NOT NULL,
                    DAY DATE NOT NULL,
                    OPENING INT NOT NULL,
                    CLOSING INT,
                    DIFFERENCE INT,
                    CONSTRAINT PK_CASH_REGISTER PRIMARY KEY (ID),
                    CONSTRAINT FK_CASH_REGISTER_UNIT FOREIGN KEY (UNIT_ID) REFERENCES EN_UNIT (ID)
                )""");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_CASH_REGISTER_UNIT_DAY ON EN_CASH_REGISTER (UNIT_ID, DAY)");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_CASH_MOVEMENT (
                    CASH_REGISTER_ID BIGINT NOT NULL,
                    POSITION INT NOT NULL,
                    KIND VARCHAR(20) NOT NULL,
                    AMOUNT INT NOT NULL,
                    HAPPENED_AT TIMESTAMP(0) NOT NULL,
                    NOTE VARCHAR(500) NOT NULL,
                    NOTE_PT VARCHAR(500),
                    NOTE_IT VARCHAR(500),
                    CONSTRAINT PK_CASH_MOVEMENT PRIMARY KEY (CASH_REGISTER_ID, POSITION),
                    CONSTRAINT FK_CASH_MOVEMENT_REGISTER FOREIGN KEY (CASH_REGISTER_ID) REFERENCES EN_CASH_REGISTER (ID)
                )""");
    }

    private void sales() {
        this.dsl.execute("CREATE SEQUENCE IF NOT EXISTS SQ_SALE START WITH 1 INCREMENT BY 1");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_SALE (
                    ID BIGINT NOT NULL,
                    UNIT_ID BIGINT NOT NULL,
                    CASH_ID BIGINT,
                    SELLER_ID BIGINT NOT NULL,
                    CUSTOMER_ID BIGINT,
                    STATUS VARCHAR(20) NOT NULL,
                    TOTAL INT NOT NULL,
                    HAPPENED_AT TIMESTAMP(0) NOT NULL,
                    CONSTRAINT PK_SALE PRIMARY KEY (ID),
                    CONSTRAINT FK_SALE_UNIT FOREIGN KEY (UNIT_ID) REFERENCES EN_UNIT (ID),
                    CONSTRAINT FK_SALE_CASH FOREIGN KEY (CASH_ID) REFERENCES EN_CASH_REGISTER (ID),
                    CONSTRAINT FK_SALE_CUSTOMER FOREIGN KEY (CUSTOMER_ID) REFERENCES EN_CUSTOMER (ID)
                )""");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_SALE_UNIT_AT ON EN_SALE (UNIT_ID, HAPPENED_AT)");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_SALE_AT ON EN_SALE (HAPPENED_AT)");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_SALE_CASH ON EN_SALE (CASH_ID)");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_SALE_CUSTOMER ON EN_SALE (CUSTOMER_ID)");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_SALE_STATUS ON EN_SALE (STATUS)");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_SALE_ITEM (
                    SALE_ID BIGINT NOT NULL,
                    POSITION INT NOT NULL,
                    KIND VARCHAR(20) NOT NULL,
                    REF_ID BIGINT NOT NULL,
                    QUANTITY INT NOT NULL,
                    PRICE INT NOT NULL,
                    DISCOUNT INT NOT NULL,
                    CONSTRAINT PK_SALE_ITEM PRIMARY KEY (SALE_ID, POSITION),
                    CONSTRAINT FK_SALE_ITEM_SALE FOREIGN KEY (SALE_ID) REFERENCES EN_SALE (ID)
                )""");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_SALE_ITEM_REF ON EN_SALE_ITEM (KIND, REF_ID)");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_SALE_PAYMENT (
                    SALE_ID BIGINT NOT NULL,
                    POSITION INT NOT NULL,
                    METHOD VARCHAR(20) NOT NULL,
                    AMOUNT INT NOT NULL,
                    INSTALLMENTS INT NOT NULL,
                    CONSTRAINT PK_SALE_PAYMENT PRIMARY KEY (SALE_ID, POSITION),
                    CONSTRAINT FK_SALE_PAYMENT_SALE FOREIGN KEY (SALE_ID) REFERENCES EN_SALE (ID)
                )""");
    }
}

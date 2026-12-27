package br.com.wdc.petshop.scripts.database;

import java.util.List;

import org.jooq.DSLContext;

import br.com.wdc.framework.migration.Migration;

/**
 * The purchase orders with their items, and the stock movements. An item's product and a movement's product and user
 * have no foreign key: a product deleted without sales leaves its past orders and movements.
 */
public final class Migration0006Orders implements Migration {

    private final DSLContext dsl;

    public Migration0006Orders(DSLContext dsl) {
        this.dsl = dsl;
    }

    @Override
    public List<Step> steps() {
        return List.of(
                Migration.step("step01_purchaseOrders", this::purchaseOrders),
                Migration.step("step02_stockMovements", this::stockMovements));
    }

    private void purchaseOrders() {
        this.dsl.execute("CREATE SEQUENCE IF NOT EXISTS SQ_PURCHASE_ORDER START WITH 1 INCREMENT BY 1");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_PURCHASE_ORDER (
                    ID BIGINT NOT NULL,
                    SUPPLIER_ID BIGINT NOT NULL,
                    UNIT_ID BIGINT NOT NULL,
                    STATUS VARCHAR(20) NOT NULL,
                    CREATED_AT TIMESTAMP(0) NOT NULL,
                    CONSTRAINT PK_PURCHASE_ORDER PRIMARY KEY (ID),
                    CONSTRAINT FK_PURCHASE_ORDER_SUPPLIER FOREIGN KEY (SUPPLIER_ID) REFERENCES EN_SUPPLIER (ID),
                    CONSTRAINT FK_PURCHASE_ORDER_UNIT FOREIGN KEY (UNIT_ID) REFERENCES EN_UNIT (ID)
                )""");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_PURCHASE_ORDER_SUPPLIER ON EN_PURCHASE_ORDER (SUPPLIER_ID)");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_PURCHASE_ORDER_UNIT ON EN_PURCHASE_ORDER (UNIT_ID)");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_PURCHASE_ORDER_ITEM (
                    ORDER_ID BIGINT NOT NULL,
                    POSITION INT NOT NULL,
                    PRODUCT_ID BIGINT NOT NULL,
                    QUANTITY INT NOT NULL,
                    COST INT NOT NULL,
                    CONSTRAINT PK_PURCHASE_ORDER_ITEM PRIMARY KEY (ORDER_ID, POSITION),
                    CONSTRAINT FK_PURCHASE_ORDER_ITEM_ORDER FOREIGN KEY (ORDER_ID) REFERENCES EN_PURCHASE_ORDER (ID)
                )""");
        this.dsl.execute(
                "CREATE INDEX IF NOT EXISTS IX_PURCHASE_ORDER_ITEM_PRODUCT ON EN_PURCHASE_ORDER_ITEM (PRODUCT_ID)");
    }

    private void stockMovements() {
        this.dsl.execute("CREATE SEQUENCE IF NOT EXISTS SQ_STOCK_MOVEMENT START WITH 1 INCREMENT BY 1");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_STOCK_MOVEMENT (
                    ID BIGINT NOT NULL,
                    PRODUCT_ID BIGINT NOT NULL,
                    UNIT_ID BIGINT NOT NULL,
                    KIND VARCHAR(20) NOT NULL,
                    QUANTITY INT NOT NULL,
                    HAPPENED_AT TIMESTAMP(0) NOT NULL,
                    USER_ID BIGINT NOT NULL,
                    CONSTRAINT PK_STOCK_MOVEMENT PRIMARY KEY (ID),
                    CONSTRAINT FK_STOCK_MOVEMENT_UNIT FOREIGN KEY (UNIT_ID) REFERENCES EN_UNIT (ID)
                )""");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_STOCK_MOVEMENT_PRODUCT ON EN_STOCK_MOVEMENT (PRODUCT_ID)");
        this.dsl.execute(
                "CREATE INDEX IF NOT EXISTS IX_STOCK_MOVEMENT_UNIT_AT ON EN_STOCK_MOVEMENT (UNIT_ID, HAPPENED_AT)");
    }
}

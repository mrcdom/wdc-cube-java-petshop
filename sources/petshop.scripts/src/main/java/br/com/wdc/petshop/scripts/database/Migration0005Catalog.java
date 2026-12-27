package br.com.wdc.petshop.scripts.database;

import java.util.List;

import org.jooq.DSLContext;

import br.com.wdc.framework.jooq.FoldedText;
import br.com.wdc.framework.migration.Migration;

/**
 * The catalog: the categories (a tree, with their attributes and ontology relations), the suppliers with their
 * contacts, the products with their tags (child tables, pet shop D27) and each product's stock level in each unit. The
 * product keeps the sums of its levels ({@code STOCK_TOTAL}, {@code MINIMUM_TOTAL}), which the levels' writes keep: the
 * list filters and orders every product by them without aggregating the levels. The trigram indexes of the folded texts
 * the lists search (pet shop D23).
 */
public final class Migration0005Catalog implements Migration {

    private final DSLContext dsl;

    public Migration0005Catalog(DSLContext dsl) {
        this.dsl = dsl;
    }

    @Override
    public List<Step> steps() {
        return List.of(
                Migration.step("step01_categories", this::categories),
                Migration.step("step02_suppliers", this::suppliers),
                Migration.step("step03_products", this::products),
                Migration.step("step04_stockLevels", this::stockLevels),
                FoldedText.foldIndex(this.dsl, "IX_CATEGORY_NAME_FOLDED", "EN_CATEGORY", "NAME"),
                FoldedText.foldIndex(this.dsl, "IX_CATEGORY_NAME_PT_FOLDED", "EN_CATEGORY", "NAME_PT"),
                FoldedText.foldIndex(this.dsl, "IX_CATEGORY_NAME_IT_FOLDED", "EN_CATEGORY", "NAME_IT"),
                FoldedText.foldIndex(this.dsl, "IX_SUPPLIER_NAME_FOLDED", "EN_SUPPLIER", "NAME"),
                FoldedText.foldIndex(this.dsl, "IX_SUPPLIER_CNPJ_FOLDED", "EN_SUPPLIER", "CNPJ"),
                FoldedText.foldIndex(this.dsl, "IX_SUPPLIER_CONTACT_NAME_FOLDED", "EN_SUPPLIER_CONTACT", "NAME"),
                FoldedText.foldIndex(this.dsl, "IX_PRODUCT_NAME_FOLDED", "EN_PRODUCT", "NAME"),
                FoldedText.foldIndex(this.dsl, "IX_PRODUCT_NAME_PT_FOLDED", "EN_PRODUCT", "NAME_PT"),
                FoldedText.foldIndex(this.dsl, "IX_PRODUCT_NAME_IT_FOLDED", "EN_PRODUCT", "NAME_IT"),
                FoldedText.foldIndex(this.dsl, "IX_PRODUCT_SKU_FOLDED", "EN_PRODUCT", "SKU"),
                FoldedText.foldIndex(this.dsl, "IX_PRODUCT_EAN_FOLDED", "EN_PRODUCT", "EAN"));
    }

    /** The tree; an attribute's name is translated, row by row (pet shop D29). */
    private void categories() {
        this.dsl.execute("CREATE SEQUENCE IF NOT EXISTS SQ_CATEGORY START WITH 1 INCREMENT BY 1");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_CATEGORY (
                    ID BIGINT NOT NULL,
                    PARENT_ID BIGINT,
                    NAME VARCHAR(100) NOT NULL,
                    NAME_PT VARCHAR(100),
                    NAME_IT VARCHAR(100),
                    CONSTRAINT PK_CATEGORY PRIMARY KEY (ID),
                    CONSTRAINT FK_CATEGORY_PARENT FOREIGN KEY (PARENT_ID) REFERENCES EN_CATEGORY (ID)
                )""");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_CATEGORY_PARENT ON EN_CATEGORY (PARENT_ID)");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_CATEGORY_ATTRIBUTE (
                    CATEGORY_ID BIGINT NOT NULL,
                    POSITION INT NOT NULL,
                    NAME VARCHAR(100) NOT NULL,
                    NAME_PT VARCHAR(100),
                    NAME_IT VARCHAR(100),
                    CONSTRAINT PK_CATEGORY_ATTRIBUTE PRIMARY KEY (CATEGORY_ID, POSITION),
                    CONSTRAINT FK_CATEGORY_ATTRIBUTE_CATEGORY FOREIGN KEY (CATEGORY_ID) REFERENCES EN_CATEGORY (ID)
                )""");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_CATEGORY_RELATION (
                    CATEGORY_ID BIGINT NOT NULL,
                    POSITION INT NOT NULL,
                    KIND VARCHAR(20) NOT NULL,
                    TARGET_ID BIGINT NOT NULL,
                    CONSTRAINT PK_CATEGORY_RELATION PRIMARY KEY (CATEGORY_ID, POSITION),
                    CONSTRAINT FK_CATEGORY_RELATION_CATEGORY FOREIGN KEY (CATEGORY_ID) REFERENCES EN_CATEGORY (ID),
                    CONSTRAINT FK_CATEGORY_RELATION_TARGET FOREIGN KEY (TARGET_ID) REFERENCES EN_CATEGORY (ID)
                )""");
    }

    private void suppliers() {
        this.dsl.execute("CREATE SEQUENCE IF NOT EXISTS SQ_SUPPLIER START WITH 1 INCREMENT BY 1");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_SUPPLIER (
                    ID BIGINT NOT NULL,
                    NAME VARCHAR(150) NOT NULL,
                    CNPJ VARCHAR(14) NOT NULL,
                    LEAD_DAYS INT NOT NULL,
                    CONSTRAINT PK_SUPPLIER PRIMARY KEY (ID)
                )""");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_SUPPLIER_CNPJ ON EN_SUPPLIER (CNPJ)");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_SUPPLIER_CONTACT (
                    SUPPLIER_ID BIGINT NOT NULL,
                    POSITION INT NOT NULL,
                    NAME VARCHAR(150) NOT NULL,
                    PHONE VARCHAR(20) NOT NULL,
                    EMAIL VARCHAR(150) NOT NULL,
                    CONSTRAINT PK_SUPPLIER_CONTACT PRIMARY KEY (SUPPLIER_ID, POSITION),
                    CONSTRAINT FK_SUPPLIER_CONTACT_SUPPLIER FOREIGN KEY (SUPPLIER_ID) REFERENCES EN_SUPPLIER (ID)
                )""");
    }

    private void products() {
        this.dsl.execute("CREATE SEQUENCE IF NOT EXISTS SQ_PRODUCT START WITH 1 INCREMENT BY 1");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_PRODUCT (
                    ID BIGINT NOT NULL,
                    SKU VARCHAR(30) NOT NULL,
                    EAN VARCHAR(13) NOT NULL,
                    NAME VARCHAR(200) NOT NULL,
                    NAME_PT VARCHAR(200),
                    NAME_IT VARCHAR(200),
                    LINE VARCHAR(200),
                    LINE_PT VARCHAR(200),
                    LINE_IT VARCHAR(200),
                    CATEGORY_ID BIGINT NOT NULL,
                    PRICE INT NOT NULL,
                    COST INT NOT NULL,
                    SUPPLIER_ID BIGINT NOT NULL,
                    ACTIVE BOOLEAN NOT NULL,
                    STOCK_TOTAL INT NOT NULL DEFAULT 0,
                    MINIMUM_TOTAL INT NOT NULL DEFAULT 0,
                    CONSTRAINT PK_PRODUCT PRIMARY KEY (ID),
                    CONSTRAINT FK_PRODUCT_CATEGORY FOREIGN KEY (CATEGORY_ID) REFERENCES EN_CATEGORY (ID),
                    CONSTRAINT FK_PRODUCT_SUPPLIER FOREIGN KEY (SUPPLIER_ID) REFERENCES EN_SUPPLIER (ID)
                )""");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_PRODUCT_CATEGORY ON EN_PRODUCT (CATEGORY_ID)");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_PRODUCT_SUPPLIER ON EN_PRODUCT (SUPPLIER_ID)");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_PRODUCT_SKU ON EN_PRODUCT (SKU)");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_PRODUCT_EAN ON EN_PRODUCT (EAN)");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_PRODUCT_TAG (
                    PRODUCT_ID BIGINT NOT NULL,
                    POSITION INT NOT NULL,
                    TAG VARCHAR(30) NOT NULL,
                    CONSTRAINT PK_PRODUCT_TAG PRIMARY KEY (PRODUCT_ID, POSITION),
                    CONSTRAINT FK_PRODUCT_TAG_PRODUCT FOREIGN KEY (PRODUCT_ID) REFERENCES EN_PRODUCT (ID)
                )""");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_PRODUCT_TAG_TAG ON EN_PRODUCT_TAG (TAG, PRODUCT_ID)");
    }

    /** One level per product in each unit. */
    private void stockLevels() {
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_STOCK_LEVEL (
                    PRODUCT_ID BIGINT NOT NULL,
                    UNIT_ID BIGINT NOT NULL,
                    QUANTITY INT NOT NULL,
                    MINIMUM INT NOT NULL,
                    BATCH VARCHAR(20) NOT NULL,
                    EXPIRES DATE,
                    CONSTRAINT PK_STOCK_LEVEL PRIMARY KEY (PRODUCT_ID, UNIT_ID),
                    CONSTRAINT FK_STOCK_LEVEL_PRODUCT FOREIGN KEY (PRODUCT_ID) REFERENCES EN_PRODUCT (ID),
                    CONSTRAINT FK_STOCK_LEVEL_UNIT FOREIGN KEY (UNIT_ID) REFERENCES EN_UNIT (ID)
                )""");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_STOCK_LEVEL_UNIT ON EN_STOCK_LEVEL (UNIT_ID)");
    }
}

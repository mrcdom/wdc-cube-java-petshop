package br.com.wdc.petshop.scripts.database;

import java.util.List;

import org.jooq.DSLContext;

import br.com.wdc.framework.migration.Migration;

/**
 * The records of the stored files (their content comes with the files, phase 2 group 8), and the campaigns with their
 * recipients. A campaign's banner and a recipient's customer have no foreign key: the demonstration's banners are drawn
 * from the campaign, and a customer may be deleted.
 */
public final class Migration0008Campaigns implements Migration {

    private final DSLContext dsl;

    public Migration0008Campaigns(DSLContext dsl) {
        this.dsl = dsl;
    }

    @Override
    public List<Step> steps() {
        return List.of(
                Migration.step("step01_files", this::files),
                Migration.step("step02_campaigns", this::campaigns));
    }

    private void files() {
        this.dsl.execute("CREATE SEQUENCE IF NOT EXISTS SQ_FILE START WITH 1 INCREMENT BY 1");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_FILE (
                    ID BIGINT NOT NULL,
                    NAME VARCHAR(255) NOT NULL,
                    TYPE VARCHAR(100) NOT NULL,
                    SIZE INT NOT NULL,
                    CREATED_AT TIMESTAMP(0) NOT NULL,
                    USER_ID BIGINT,
                    CONSTRAINT PK_FILE PRIMARY KEY (ID)
                )""");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_FILE_USER ON EN_FILE (USER_ID)");
    }

    private void campaigns() {
        this.dsl.execute("CREATE SEQUENCE IF NOT EXISTS SQ_CAMPAIGN START WITH 1 INCREMENT BY 1");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_CAMPAIGN (
                    ID BIGINT NOT NULL,
                    TITLE VARCHAR(200) NOT NULL,
                    TITLE_PT VARCHAR(200),
                    TITLE_IT VARCHAR(200),
                    HTML TEXT NOT NULL,
                    HTML_PT TEXT,
                    HTML_IT TEXT,
                    BANNER_ID BIGINT,
                    AUDIENCE_FILTER VARCHAR(200) NOT NULL,
                    STATUS VARCHAR(20) NOT NULL,
                    CONSTRAINT PK_CAMPAIGN PRIMARY KEY (ID)
                )""");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_CAMPAIGN_RECIPIENT (
                    CAMPAIGN_ID BIGINT NOT NULL,
                    POSITION INT NOT NULL,
                    CUSTOMER_ID BIGINT NOT NULL,
                    CONSTRAINT PK_CAMPAIGN_RECIPIENT PRIMARY KEY (CAMPAIGN_ID, POSITION),
                    CONSTRAINT FK_CAMPAIGN_RECIPIENT_CAMPAIGN FOREIGN KEY (CAMPAIGN_ID) REFERENCES EN_CAMPAIGN (ID)
                )""");
        this.dsl.execute(
                "CREATE INDEX IF NOT EXISTS IX_CAMPAIGN_RECIPIENT_CUSTOMER ON EN_CAMPAIGN_RECIPIENT (CUSTOMER_ID)");
    }
}

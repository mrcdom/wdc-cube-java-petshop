package br.com.wdc.petshop.scripts.database;

import java.util.List;

import org.jooq.DSLContext;

import br.com.wdc.framework.migration.Migration;

/**
 * A campaign's audience in columns of its own (pet shop D59), no longer the text {@code key=value;key=value} that only
 * the code could read: the species and the unit by foreign key, the opt-in, and the customers' situation among those
 * the pet shop knows. The campaigns already written keep their audience: each part the text had and the database knows
 * (a species, a unit, a situation of the list) goes to its column, and the rest is left out, as every reader of the
 * text did.
 */
public final class Migration0011CampaignAudience implements Migration {

    private final DSLContext dsl;

    public Migration0011CampaignAudience(DSLContext dsl) {
        this.dsl = dsl;
    }

    @Override
    public List<Step> steps() {
        return List.of(
                Migration.step("step01_columns", this::columns),
                Migration.step("step02_from_the_text", this::fromTheText),
                Migration.step("step03_without_the_text", this::withoutTheText));
    }

    private void columns() {
        this.dsl.execute(
                """
                        ALTER TABLE EN_CAMPAIGN
                            ADD COLUMN IF NOT EXISTS AUDIENCE_SPECIES_ID VARCHAR(20),
                            ADD COLUMN IF NOT EXISTS AUDIENCE_UNIT_ID BIGINT,
                            ADD COLUMN IF NOT EXISTS AUDIENCE_MARKETING BOOLEAN NOT NULL DEFAULT FALSE,
                            ADD COLUMN IF NOT EXISTS AUDIENCE_SITUATION VARCHAR(20),
                            ADD CONSTRAINT FK_CAMPAIGN_AUDIENCE_SPECIES FOREIGN KEY (AUDIENCE_SPECIES_ID) REFERENCES EN_SPECIES (ID),
                            ADD CONSTRAINT FK_CAMPAIGN_AUDIENCE_UNIT FOREIGN KEY (AUDIENCE_UNIT_ID) REFERENCES EN_UNIT (ID),
                            ADD CONSTRAINT CK_CAMPAIGN_AUDIENCE_SITUATION
                                CHECK (AUDIENCE_SITUATION IN ('ACTIVE', 'INACTIVE', 'DEBTOR'))""");
    }

    private void fromTheText() {
        // the value after "key=" in the text, the first time the key comes (no "?" in the SQL: jOOQ would take it for a
        // parameter)
        this.dsl.execute(
                """
                        UPDATE EN_CAMPAIGN c SET
                            AUDIENCE_SPECIES_ID = (SELECT s.ID FROM EN_SPECIES s
                                WHERE s.ID = (regexp_match(c.AUDIENCE_FILTER, '(^|;)\\s*species\\s*=\\s*([^;\\s]+)'))[2]),
                            AUDIENCE_UNIT_ID = (SELECT u.ID FROM EN_UNIT u
                                WHERE u.ID::TEXT = (regexp_match(c.AUDIENCE_FILTER, '(^|;)\\s*unit\\s*=\\s*([0-9]+)'))[2]),
                            AUDIENCE_MARKETING = c.AUDIENCE_FILTER ~ '(^|;)\\s*marketing\\s*=\\s*1\\s*(;|$)',
                            AUDIENCE_SITUATION = (SELECT v.SITUATION FROM (VALUES ('ACTIVE'), ('INACTIVE'), ('DEBTOR')) v (SITUATION)
                                WHERE v.SITUATION = upper((regexp_match(c.AUDIENCE_FILTER,
                                    '(^|;)\\s*situation\\s*=\\s*([^;\\s]+)'))[2]))""");
    }

    private void withoutTheText() {
        this.dsl.execute("ALTER TABLE EN_CAMPAIGN DROP COLUMN IF EXISTS AUDIENCE_FILTER");
    }
}

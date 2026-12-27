package br.com.wdc.petshop.scripts.database;

import java.util.List;

import org.jooq.DSLContext;

import br.com.wdc.framework.migration.Migration;

/**
 * The species and their breeds. A translated text has three columns: the default one, in English ({@code NAME}), and
 * one per language ({@code NAME_PT}, {@code NAME_IT}), empty where it is not translated.
 */
public final class Migration0002Taxonomy implements Migration {

    private final DSLContext dsl;

    public Migration0002Taxonomy(DSLContext dsl) {
        this.dsl = dsl;
    }

    @Override
    public List<Step> steps() {
        return List.of(
                Migration.step("step01_species", this::species),
                Migration.step("step02_breeds", this::breeds));
    }

    /** A text key; {@code POS} keeps the order they were made in, the species' order. */
    private void species() {
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_SPECIES (
                    ID VARCHAR(20) NOT NULL,
                    POS BIGINT GENERATED ALWAYS AS IDENTITY,
                    NAME VARCHAR(100) NOT NULL,
                    NAME_PT VARCHAR(100),
                    NAME_IT VARCHAR(100),
                    CONSTRAINT PK_SPECIES PRIMARY KEY (ID)
                )""");
    }

    private void breeds() {
        this.dsl.execute("CREATE SEQUENCE IF NOT EXISTS SQ_BREED START WITH 1 INCREMENT BY 1");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_BREED (
                    ID BIGINT NOT NULL,
                    SPECIES_ID VARCHAR(20) NOT NULL,
                    BREED_GROUP VARCHAR(100) NOT NULL,
                    BREED_GROUP_PT VARCHAR(100),
                    BREED_GROUP_IT VARCHAR(100),
                    NAME VARCHAR(100) NOT NULL,
                    NAME_PT VARCHAR(100),
                    NAME_IT VARCHAR(100),
                    SIZE VARCHAR(2),
                    CONSTRAINT PK_BREED PRIMARY KEY (ID),
                    CONSTRAINT FK_BREED_SPECIES FOREIGN KEY (SPECIES_ID) REFERENCES EN_SPECIES (ID)
                )""");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_BREED_SPECIES ON EN_BREED (SPECIES_ID)");
    }
}

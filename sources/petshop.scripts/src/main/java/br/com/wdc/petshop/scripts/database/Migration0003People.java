package br.com.wdc.petshop.scripts.database;

import java.util.List;

import org.jooq.DSLContext;

import br.com.wdc.framework.jooq.FoldedText;
import br.com.wdc.framework.migration.Migration;

/**
 * The customers and their phones, the pets with their weighings and photos, the vaccines and the medical notes; the
 * seed's anchor; and the trigram indexes of the folded texts the lists search (the framework's {@link FoldedText},
 * which runs before this migration).
 *
 * <p>
 * The foreign keys guard what the application checks before deleting (a pet's customer, a vaccine's pet). A
 * reference that may outlive its record has none: the customer who referred another, the author of a note, a file.
 * </p>
 */
public final class Migration0003People implements Migration {

    private final DSLContext dsl;

    public Migration0003People(DSLContext dsl) {
        this.dsl = dsl;
    }

    @Override
    public List<Step> steps() {
        return List.of(
                Migration.step("step01_demoMeta", this::demoMeta),
                Migration.step("step02_customers", this::customers),
                Migration.step("step03_pets", this::pets),
                Migration.step("step04_vaccines", this::vaccines),
                Migration.step("step05_medicalNotes", this::medicalNotes),
                FoldedText.foldIndex(this.dsl, "IX_CUSTOMER_NAME_FOLDED", "EN_CUSTOMER", "NAME"),
                FoldedText.foldIndex(this.dsl, "IX_CUSTOMER_CPF_FOLDED", "EN_CUSTOMER", "CPF"),
                FoldedText.foldIndex(this.dsl, "IX_CUSTOMER_EMAIL_FOLDED", "EN_CUSTOMER", "EMAIL"),
                FoldedText.foldIndex(this.dsl, "IX_CUSTOMER_PHONE_FOLDED", "EN_CUSTOMER_PHONE", "PHONE"),
                FoldedText.foldIndex(this.dsl, "IX_PET_NAME_FOLDED", "EN_PET", "NAME"),
                FoldedText.foldIndex(this.dsl, "IX_USER_NAME_FOLDED", "EN_USER", "NAME"));
    }

    /** The seed's anchor (the database's "today") and version: one row (pet shop D22). */
    private void demoMeta() {
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_DEMO_META (
                    ID INT NOT NULL,
                    ANCHOR DATE NOT NULL,
                    SEED_VERSION INT NOT NULL,
                    SEED_MS INT NOT NULL,
                    CONSTRAINT PK_DEMO_META PRIMARY KEY (ID),
                    CONSTRAINT CK_DEMO_META_ONE CHECK (ID = 1)
                )""");
    }

    private void customers() {
        this.dsl.execute("CREATE SEQUENCE IF NOT EXISTS SQ_CUSTOMER START WITH 1 INCREMENT BY 1");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_CUSTOMER (
                    ID BIGINT NOT NULL,
                    NAME VARCHAR(200) NOT NULL,
                    CPF VARCHAR(11) NOT NULL,
                    EMAIL VARCHAR(200) NOT NULL,
                    CEP VARCHAR(8) NOT NULL,
                    ADDRESS VARCHAR(300) NOT NULL,
                    REFERRED_BY BIGINT,
                    MARKETING BOOLEAN NOT NULL,
                    BALANCE INT NOT NULL,
                    CREATED_AT TIMESTAMP(0) NOT NULL,
                    UNIT_ID BIGINT NOT NULL,
                    CONSTRAINT PK_CUSTOMER PRIMARY KEY (ID),
                    CONSTRAINT FK_CUSTOMER_UNIT FOREIGN KEY (UNIT_ID) REFERENCES EN_UNIT (ID)
                )""");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_CUSTOMER_UNIT ON EN_CUSTOMER (UNIT_ID)");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_CUSTOMER_CPF ON EN_CUSTOMER (CPF)");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_CUSTOMER_EMAIL ON EN_CUSTOMER (EMAIL)");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_CUSTOMER_REFERRED_BY ON EN_CUSTOMER (REFERRED_BY)");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_CUSTOMER_PHONE (
                    CUSTOMER_ID BIGINT NOT NULL,
                    POSITION INT NOT NULL,
                    PHONE VARCHAR(20) NOT NULL,
                    CONSTRAINT PK_CUSTOMER_PHONE PRIMARY KEY (CUSTOMER_ID, POSITION),
                    CONSTRAINT FK_CUSTOMER_PHONE_CUSTOMER FOREIGN KEY (CUSTOMER_ID) REFERENCES EN_CUSTOMER (ID)
                )""");
    }

    private void pets() {
        this.dsl.execute("CREATE SEQUENCE IF NOT EXISTS SQ_PET START WITH 1 INCREMENT BY 1");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_PET (
                    ID BIGINT NOT NULL,
                    CUSTOMER_ID BIGINT NOT NULL,
                    NAME VARCHAR(100) NOT NULL,
                    SPECIES_ID VARCHAR(20) NOT NULL,
                    BREED_ID BIGINT,
                    SIZE VARCHAR(2) NOT NULL,
                    SEX CHAR(1) NOT NULL,
                    COAT VARCHAR(100) NOT NULL,
                    COAT_PT VARCHAR(100),
                    COAT_IT VARCHAR(100),
                    BIRTH DATE,
                    NEUTERED BOOLEAN NOT NULL,
                    MAIN_PHOTO_ID BIGINT,
                    FATHER_ID BIGINT,
                    MOTHER_ID BIGINT,
                    ALLERGIES VARCHAR(500) NOT NULL,
                    ALLERGIES_PT VARCHAR(500),
                    ALLERGIES_IT VARCHAR(500),
                    CONSTRAINT PK_PET PRIMARY KEY (ID),
                    CONSTRAINT FK_PET_CUSTOMER FOREIGN KEY (CUSTOMER_ID) REFERENCES EN_CUSTOMER (ID),
                    CONSTRAINT FK_PET_SPECIES FOREIGN KEY (SPECIES_ID) REFERENCES EN_SPECIES (ID),
                    CONSTRAINT FK_PET_BREED FOREIGN KEY (BREED_ID) REFERENCES EN_BREED (ID),
                    CONSTRAINT FK_PET_FATHER FOREIGN KEY (FATHER_ID) REFERENCES EN_PET (ID),
                    CONSTRAINT FK_PET_MOTHER FOREIGN KEY (MOTHER_ID) REFERENCES EN_PET (ID)
                )""");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_PET_CUSTOMER ON EN_PET (CUSTOMER_ID)");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_PET_SPECIES ON EN_PET (SPECIES_ID)");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_PET_BREED ON EN_PET (BREED_ID)");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_PET_FATHER ON EN_PET (FATHER_ID)");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_PET_MOTHER ON EN_PET (MOTHER_ID)");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_PET_WEIGHT (
                    PET_ID BIGINT NOT NULL,
                    POSITION INT NOT NULL,
                    WEIGHED_ON DATE NOT NULL,
                    GRAMS INT NOT NULL,
                    CONSTRAINT PK_PET_WEIGHT PRIMARY KEY (PET_ID, POSITION),
                    CONSTRAINT FK_PET_WEIGHT_PET FOREIGN KEY (PET_ID) REFERENCES EN_PET (ID)
                )""");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_PET_PHOTO (
                    PET_ID BIGINT NOT NULL,
                    POSITION INT NOT NULL,
                    FILE_ID BIGINT NOT NULL,
                    CONSTRAINT PK_PET_PHOTO PRIMARY KEY (PET_ID, POSITION),
                    CONSTRAINT FK_PET_PHOTO_PET FOREIGN KEY (PET_ID) REFERENCES EN_PET (ID)
                )""");
    }

    private void vaccines() {
        this.dsl.execute("CREATE SEQUENCE IF NOT EXISTS SQ_VACCINE START WITH 1 INCREMENT BY 1");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_VACCINE (
                    ID BIGINT NOT NULL,
                    PET_ID BIGINT NOT NULL,
                    NAME VARCHAR(100) NOT NULL,
                    NAME_PT VARCHAR(100),
                    NAME_IT VARCHAR(100),
                    APPLIED_ON DATE NOT NULL,
                    BATCH VARCHAR(40) NOT NULL,
                    NEXT_DOSE DATE,
                    CONSTRAINT PK_VACCINE PRIMARY KEY (ID),
                    CONSTRAINT FK_VACCINE_PET FOREIGN KEY (PET_ID) REFERENCES EN_PET (ID)
                )""");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_VACCINE_PET ON EN_VACCINE (PET_ID)");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_VACCINE_NEXT_DOSE ON EN_VACCINE (NEXT_DOSE)");
    }

    private void medicalNotes() {
        this.dsl.execute("CREATE SEQUENCE IF NOT EXISTS SQ_MEDICAL_NOTE START WITH 1 INCREMENT BY 1");
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_MEDICAL_NOTE (
                    ID BIGINT NOT NULL,
                    PET_ID BIGINT NOT NULL,
                    WRITTEN_AT TIMESTAMP(0) NOT NULL,
                    VET_ID BIGINT NOT NULL,
                    HTML TEXT NOT NULL,
                    HTML_PT TEXT,
                    HTML_IT TEXT,
                    CONSTRAINT PK_MEDICAL_NOTE PRIMARY KEY (ID),
                    CONSTRAINT FK_MEDICAL_NOTE_PET FOREIGN KEY (PET_ID) REFERENCES EN_PET (ID)
                )""");
        this.dsl.execute("CREATE INDEX IF NOT EXISTS IX_MEDICAL_NOTE_PET ON EN_MEDICAL_NOTE (PET_ID)");
    }
}

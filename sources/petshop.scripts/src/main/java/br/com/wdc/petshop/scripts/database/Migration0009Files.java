package br.com.wdc.petshop.scripts.database;

import java.util.List;

import org.jooq.DSLContext;

import br.com.wdc.framework.migration.Migration;

/**
 * The stored files' contents (one row per file, apart from its record) and the medical notes' attachments (a child
 * table of the note, pet shop D27). The pet's photos have their table since the people (migration 3). An attachment's
 * file has no foreign key, as a photo's: the record and the content are written apart.
 */
public final class Migration0009Files implements Migration {

    private final DSLContext dsl;

    public Migration0009Files(DSLContext dsl) {
        this.dsl = dsl;
    }

    @Override
    public List<Step> steps() {
        return List.of(
                Migration.step("step01_fileContents", this::fileContents),
                Migration.step("step02_noteAttachments", this::noteAttachments));
    }

    private void fileContents() {
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_FILE_CONTENT (
                    ID BIGINT NOT NULL,
                    TYPE VARCHAR(100) NOT NULL,
                    DATA BYTEA NOT NULL,
                    CONSTRAINT PK_FILE_CONTENT PRIMARY KEY (ID)
                )""");
    }

    private void noteAttachments() {
        this.dsl.execute("""
                CREATE TABLE IF NOT EXISTS EN_MEDICAL_NOTE_ATTACHMENT (
                    NOTE_ID BIGINT NOT NULL,
                    POSITION INT NOT NULL,
                    FILE_ID BIGINT NOT NULL,
                    CONSTRAINT PK_MEDICAL_NOTE_ATTACHMENT PRIMARY KEY (NOTE_ID, POSITION),
                    CONSTRAINT FK_MEDICAL_NOTE_ATTACHMENT_NOTE FOREIGN KEY (NOTE_ID) REFERENCES EN_MEDICAL_NOTE (ID)
                )""");
    }
}

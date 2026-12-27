package br.com.wdc.petshop.persistence.repository;

import static br.com.wdc.petshop.persistence.scheme.Tables.EN_FILE_CONTENT;

import br.com.wdc.petshop.domain.filerecord.FileStore;
import br.com.wdc.petshop.domain.filerecord.StoredContent;

/** The stored files' contents over jOOQ: {@code EN_FILE_CONTENT}, one row per file, written again on a second put. */
public class FileStoreImpl extends BaseRepositoryImpl implements FileStore {

    @Override
    public void put(StoredContent content) {
        var c = EN_FILE_CONTENT;
        dsl().insertInto(c)
                .set(c.ID, content.id())
                .set(c.TYPE, content.type())
                .set(c.DATA, content.data())
                .onConflict(c.ID)
                .doUpdate()
                .set(c.TYPE, content.type())
                .set(c.DATA, content.data())
                .execute();
    }

    @Override
    public StoredContent get(long fileId) {
        var c = EN_FILE_CONTENT;
        var row = dsl().select(c.TYPE, c.DATA)
                .from(c)
                .where(c.ID.eq(fileId))
                .fetchOne();
        return row == null ? null : new StoredContent(fileId, row.value1(), row.value2());
    }

    @Override
    public boolean remove(long fileId) {
        return dsl().deleteFrom(EN_FILE_CONTENT)
                .where(EN_FILE_CONTENT.ID.eq(fileId))
                .execute() > 0;
    }
}

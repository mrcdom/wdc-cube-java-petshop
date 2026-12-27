package br.com.wdc.petshop.domain.filerecord;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.petshop.domain.user.User;

/** The records of the stored files (their content is stored apart). By key. A delete needs a criterion. */
public interface FileRecordRepository extends Repository<FileRecord, FileRecordCriteria, Long> {

    AtomicReference<FileRecordRepository> BEAN = new AtomicReference<>();

    @Override
    default FileRecord newProjection() {
        var pv = ProjectionValues.INSTANCE;
        return new FileRecord()
                .withId(pv.i64)
                .withName(pv.str)
                .withType(pv.str)
                .withSize(pv.i32)
                .withCreatedAt(LocalDateTime.MIN)
                .withUser(new User().withId(pv.i64));
    }

    @Override
    default FileRecord fetchById(Long fileId, FileRecord projection) {
        if (fileId == null) {
            return null;
        }
        var found = fetch(new FileRecordCriteria()
                .withFileId(fileId)
                .withProjection(projection != null ? projection : newProjection()), 0, 1);
        return found.isEmpty() ? null : found.get(0);
    }
}

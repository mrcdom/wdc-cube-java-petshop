package br.com.wdc.petshop.domain.filerecord;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.petshop.domain.user.User;

/** The records of the stored files (their content is stored apart). By key. A delete needs a criterion. */
public interface FileRecordRepository extends Repository<FileRecord, FileRecordCriteria, Long> {

    AtomicReference<FileRecordRepository> BEAN = new AtomicReference<>();

    @Override
    default FileRecord newProjection() {
        return new FileRecord()
                .withId(PV.i64)
                .withName(PV.str)
                .withType(PV.str)
                .withSize(PV.i32)
                .withCreatedAt(LocalDateTime.MIN)
                .withUser(new User().withId(PV.i64));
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

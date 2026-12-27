package br.com.wdc.petshop.domain.medicalnote;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.petshop.domain.AmbientRepository;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.user.User;

/**
 * The medical notes. The text is translated. The attachments are owned: an insert writes them, an update rewrites them
 * when projected and changed, a delete takes them along (their files stay: the caller removes them). Without ordering,
 * by key. A delete needs a criterion.
 */
public interface MedicalNoteRepository
        extends Repository<MedicalNote, MedicalNoteCriteria, Long>, AmbientRepository<MedicalNoteRepository> {

    AtomicReference<MedicalNoteRepository> BEAN = new AtomicReference<>();

    @Override
    default MedicalNote newProjection() {
        var pv = ProjectionValues.INSTANCE;
        return new MedicalNote()
                .withId(pv.i64)
                .withPet(new Pet().withId(pv.i64))
                .withDate(LocalDateTime.MIN)
                .withVet(new User().withId(pv.i64))
                .withHtml(pv.str);
    }

    @Override
    default MedicalNote fetchById(Long noteId, MedicalNote projection) {
        if (noteId == null) {
            return null;
        }
        var found = fetch(new MedicalNoteCriteria()
                .withNoteId(noteId)
                .withProjection(projection != null ? projection : newProjection()), 0, 1);
        return found.isEmpty() ? null : found.get(0);
    }
}

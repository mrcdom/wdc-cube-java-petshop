package br.com.wdc.petshop.api.impl.pet;

import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.pet.MedicalNoteQuery;
import br.com.wdc.petshop.api.pet.MedicalNoteQuery.MedicalNoteRow;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteCriteria;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteRepository;
import br.com.wdc.petshop.domain.pet.PetRepository;

/** A pet's medical notes, the most recent first, for any member of the staff. */
public final class MedicalNoteQueryImpl implements ApiImpl<MedicalNoteQuery, List<MedicalNoteRow>> {

    /** The most notes a record brings. */
    private static final int MOST = 500;

    @Override
    public List<MedicalNoteRow> run(MedicalNoteQuery action, ApiContext context) {
        context.requireUser();
        var ambient = PetshopAmbients.of(context);
        var petId = PetRows.require(PetRepository.BEAN.get()
                .with(ambient), action.petId());
        return MedicalNoteRepository.BEAN.get()
                .with(ambient)
                .fetch(new MedicalNoteCriteria().withPetId(petId)
                        .withOrderBy(MedicalNoteCriteria.OrderBy.MOST_RECENT_FIRST)
                        .withProjection(MedicalNotes.projection()), 0, MOST)
                .stream()
                .map(MedicalNotes::rowOf)
                .toList();
    }
}

package br.com.wdc.petshop.api.impl.pet;

import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.pet.MedicalNoteQuery;
import br.com.wdc.petshop.api.pet.MedicalNoteQuery.MedicalNoteRow;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteCriteria;

/** A pet's medical notes, the most recent first, for any member of the staff. */
public final class MedicalNoteQueryImpl implements ApiImpl<MedicalNoteQuery, List<MedicalNoteRow>> {

    /** The most notes a record brings. */
    private static final int MOST = 500;

    @Override
    public List<MedicalNoteRow> run(MedicalNoteQuery action, ApiContext context) {
        context.requireUser();
        var repos = Repos.of(context);
        var petId = new AuxPetLookup(repos).require(action.petId());
        return repos.medicalNotes()
                .fetch(new MedicalNoteCriteria()
                        .withPetId(petId)
                        .withOrderBy(MedicalNoteCriteria.OrderBy.MOST_RECENT_FIRST)
                        .withProjection(AuxMedicalNoteRows.projection()), 0, MOST)
                .stream()
                .map(AuxMedicalNoteRows::rowOf)
                .toList();
    }
}

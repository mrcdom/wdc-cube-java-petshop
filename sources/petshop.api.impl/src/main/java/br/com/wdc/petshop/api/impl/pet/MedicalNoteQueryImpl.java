package br.com.wdc.petshop.api.impl.pet;

import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.pet.MedicalNoteQuery;
import br.com.wdc.petshop.api.pet.MedicalNoteQuery.MedicalNoteRow;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteCriteria;

/** A pet's medical notes, the most recent first, for any member of the staff. */
public final class MedicalNoteQueryImpl implements ApiCall<MedicalNoteQuery, List<MedicalNoteRow>> {

    /** The most notes a record brings. */
    private static final int MOST = 500;

    private final ApiContext context;

    private final Repos repos;

    MedicalNoteQueryImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public List<MedicalNoteRow> run(MedicalNoteQuery action) {
        this.context.requireUser();
        var petId = new AuxPetLookup(this.repos).require(action.petId());
        return this.repos.medicalNotes()
                .fetch(new MedicalNoteCriteria()
                        .withPetId(petId)
                        .withOrderBy(MedicalNoteCriteria.OrderBy.MOST_RECENT_FIRST)
                        .withProjection(AuxMedicalNoteRows.projection()), 0, MOST)
                .stream()
                .map(AuxMedicalNoteRows::rowOf)
                .toList();
    }
}

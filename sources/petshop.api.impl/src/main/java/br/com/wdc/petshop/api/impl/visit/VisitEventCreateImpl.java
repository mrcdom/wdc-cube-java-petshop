package br.com.wdc.petshop.api.impl.visit;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Map;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.visit.VisitEventCreate;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;
import br.com.wdc.petshop.api.visit.VisitStructs;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.visit.VisitEvent;
import br.com.wdc.petshop.domain.visit.VisitRepository;
import br.com.wdc.petshop.domain.visit.VisitStatus;

/** Moves a visit to another status, as {@link VisitStructs#NEXT} allows, recording it in the timeline. */
public final class VisitEventCreateImpl implements ApiImpl<VisitEventCreate, VisitRow> {

    @Override
    public VisitRow run(VisitEventCreate action, ApiContext context) {
        var user = context.requireUser();
        var ambient = PetshopAmbients.of(context);
        var stored = new AuxVisitLookup(ambient).find(action.visitId());
        var fields = action.event();
        var asked = fields == null ? null : fields.status();
        if (asked == null) {
            throw new ApiException(VisitStructs.Error.INVALID_STATUS);
        }
        var current = Codes.as(VisitStructs.VisitStatus.class, stored.status());
        if (!current.next()
                .contains(asked)) {
            throw new ApiException(VisitStructs.Error.TRANSITION, Map.of("from", current.name(), "to", asked.name()));
        }
        var note = AuxVisitFieldsReader.notes(fields.note(), VisitStructs.NOTE_MAX);
        var status = Codes.as(VisitStatus.class, asked);
        var events = new ArrayList<>(stored.events());
        events.add(new VisitEvent().withAt(LocalDateTime.now(context.clock())
                .truncatedTo(ChronoUnit.MINUTES))
                .withStatus(status)
                .withUser(new User().withId(user.userId()))
                .withNote(note));
        var projection = AuxVisitRows.recordProjection();
        VisitRepository.BEAN.get()
                .with(ambient)
                .update(AuxVisitRows.recordProjection()
                        .withId(stored.id())
                        .withUnit(stored.unit())
                        .withPet(stored.pet())
                        .withServices(stored.services())
                        .withProfessional(stored.professional())
                        .withStart(stored.start())
                        .withEnd(stored.end())
                        .withStatus(status)
                        .withNotes(stored.notes())
                        .withEvents(events), stored, projection);
        return new AuxVisitLookup(ambient).row(stored.id());
    }
}

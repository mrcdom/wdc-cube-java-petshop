package br.com.wdc.petshop.api.impl.visit;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.visit.VisitCreate;
import br.com.wdc.petshop.api.visit.VisitStructs;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetRepository;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.visit.Visit;
import br.com.wdc.petshop.domain.visit.VisitEvent;
import br.com.wdc.petshop.domain.visit.VisitRepository;
import br.com.wdc.petshop.domain.visit.VisitService;
import br.com.wdc.petshop.domain.visit.VisitStatus;

/**
 * Books a visit at one of the caller's units: the pet, the services, the professional and the start checked (not more
 * than 15 minutes in the past); it is born SCHEDULED, the first event of its timeline.
 */
public final class VisitCreateImpl implements ApiImpl<VisitCreate, VisitRow> {

    /** How far in the past a start may be: the booking of what is about to start. */
    static final int GRACE_MINUTES = 15;

    @Override
    public VisitRow run(VisitCreate action, ApiContext context) {
        var user = context.requireRole(VisitCreate.ROLES);
        var fields = action.visit();
        if (fields == null) {
            throw new InvalidRequestException("visit: the unit, the pet, the services, the professional and the start");
        }
        var unitId = UserUnits.chosen(fields.unitId(), context, VisitStructs.Error.UNIT_NOT_YOURS);
        var ambient = PetshopAmbients.of(context);
        var pet = fields.petId() == null ? null
                : PetRepository.BEAN.get()
                        .with(ambient)
                        .fetchById(fields.petId(), new Pet().withId(ProjectionValues.INSTANCE.i64));
        if (pet == null) {
            throw new ApiException(VisitStructs.Error.PET_MISSING);
        }
        var services = new AuxVisitFieldsReader(ambient).services(fields.serviceIds());
        var professional = new AuxVisitLookup(ambient).professional(fields.professionalId());
        var start = AuxVisitFieldsReader.start(fields.start());
        var now = LocalDateTime.now(context.clock())
                .truncatedTo(ChronoUnit.MINUTES);
        if (start.isBefore(now.minusMinutes(GRACE_MINUTES))) {
            throw new ApiException(VisitStructs.Error.PAST);
        }
        var end = new AuxSlotCheck(ambient).checkSlot(unitId, services, professional, start, null);
        var notes = AuxVisitFieldsReader.notes(fields.notes(), VisitStructs.NOTES_MAX);
        var lines = new ArrayList<VisitService>();
        for (var service : services) {
            lines.add(new VisitService().withService(new Service().withId(service.id())));
        }
        var visit = new Visit().withUnit(new Unit().withId(unitId))
                .withPet(new Pet().withId(pet.id()))
                .withServices(lines)
                .withProfessional(new User().withId(professional.id()))
                .withStart(start)
                .withEnd(end)
                .withStatus(VisitStatus.SCHEDULED)
                .withNotes(notes)
                .withEvents(List.of(new VisitEvent().withAt(now)
                        .withStatus(VisitStatus.SCHEDULED)
                        .withUser(new User().withId(user.userId()))
                        .withNote("")));
        VisitRepository.BEAN.get()
                .with(ambient)
                .insert(visit);
        return new AuxVisitLookup(ambient).row(visit.id());
    }
}

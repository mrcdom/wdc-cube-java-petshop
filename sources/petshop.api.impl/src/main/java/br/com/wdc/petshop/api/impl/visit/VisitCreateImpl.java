package br.com.wdc.petshop.api.impl.visit;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.security.SecurityContext;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.visit.VisitCreate;
import br.com.wdc.petshop.api.visit.VisitStructs;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.visit.Visit;
import br.com.wdc.petshop.domain.visit.VisitEvent;
import br.com.wdc.petshop.domain.visit.VisitService;
import br.com.wdc.petshop.domain.visit.VisitStatus;

/**
 * Books a visit at one of the caller's units: the pet, the services, the professional and the start checked (not more
 * than 15 minutes in the past); it is born SCHEDULED, the first event of its timeline.
 */
public final class VisitCreateImpl implements ApiCall<VisitCreate, VisitRow> {

    /** How far in the past a start may be: the booking of what is about to start. */
    static final int GRACE_MINUTES = 15;

    private final ApiContext context;

    /** Who calls: checked before the transaction opens. */
    private final SecurityContext user;

    private final Repos repos;

    VisitCreateImpl(ApiContext context) {
        this.user = context.requireRole(VisitCreate.ROLES);
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public VisitRow run(VisitCreate action) {
        var fields = action.visit();
        if (fields == null) {
            throw new InvalidRequestException("visit: the unit, the pet, the services, the professional and the start");
        }
        var unitId = UserUnits.chosen(fields.unitId(), this.context, VisitStructs.Error.UNIT_NOT_YOURS);
        var petId = petOf(fields.petId());
        var services = new AuxVisitFieldsReader(this.repos).services(fields.serviceIds());
        var professional = new AuxVisitLookup(this.repos).professional(fields.professionalId());
        var now = LocalDateTime.now(this.context.clock())
                .truncatedTo(ChronoUnit.MINUTES);
        var start = AuxVisitFieldsReader.start(fields.start());
        if (start.isBefore(now.minusMinutes(GRACE_MINUTES))) {
            throw new ApiException(VisitStructs.Error.PAST);
        }
        var end = new AuxSlotCheck(this.repos).checkSlot(unitId, services, professional, start, null);
        var visit = new Visit()
                .withUnit(new Unit().withId(unitId))
                .withPet(new Pet().withId(petId))
                .withServices(services.stream()
                        .map(service -> new VisitService().withService(new Service().withId(service.id())))
                        .toList())
                .withProfessional(new User().withId(professional.id()))
                .withStart(start)
                .withEnd(end)
                .withStatus(VisitStatus.SCHEDULED)
                .withNotes(AuxVisitFieldsReader.notes(fields.notes(), VisitStructs.NOTES_MAX))
                .withEvents(List.of(new VisitEvent()
                        .withAt(now)
                        .withStatus(VisitStatus.SCHEDULED)
                        .withUser(new User().withId(this.user.userId()))
                        .withNote("")));
        this.repos.visits()
                .insert(visit);
        return new AuxVisitLookup(this.repos).row(visit.id());
    }

    /** The pet's key, a pet there is. */
    private long petOf(Long petId) {
        var pet = petId == null ? null
                : this.repos.pets()
                        .fetchById(petId, new Pet().withId(PV.i64));
        if (pet == null) {
            throw new ApiException(VisitStructs.Error.PET_MISSING);
        }
        return pet.id();
    }
}

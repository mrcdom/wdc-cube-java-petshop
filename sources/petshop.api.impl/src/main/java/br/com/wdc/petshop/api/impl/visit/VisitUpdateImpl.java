package br.com.wdc.petshop.api.impl.visit;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.security.SecurityContext;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.visit.VisitStructs;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitChanges;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;
import br.com.wdc.petshop.api.visit.VisitUpdate;
import br.com.wdc.petshop.domain.TranslatedText;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.visit.Visit;
import br.com.wdc.petshop.domain.visit.VisitEvent;
import br.com.wdc.petshop.domain.visit.VisitService;
import br.com.wdc.petshop.domain.visit.VisitStatus;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.i18n.PetshopMessages.Language;

/**
 * Reschedules a visit or saves its notes: only the fields given. A new start, professional or services are checked as a
 * booking's (the visit's own time aside), and only a scheduled or confirmed visit moves. A new start goes into the
 * timeline, its note written in the three languages.
 */
public final class VisitUpdateImpl implements ApiCall<VisitUpdate, VisitRow> {

    private final ApiContext context;

    /** Who calls: checked before the transaction opens. */
    private final SecurityContext user;

    private final Repos repos;

    VisitUpdateImpl(ApiContext context) {
        this.user = context.requireUser();
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public VisitRow run(VisitUpdate action) {
        var changes = action.changes();
        if (changes == null) {
            throw new InvalidRequestException("changes: the start, the professional, the services or the notes");
        }
        var stored = new AuxVisitLookup(this.repos).find(action.visitId());
        var serviceIds = changes.serviceIds() == null || changes.serviceIds()
                .isEmpty() ? null : changes.serviceIds();
        var moving = changes.start() != null || changes.professionalId() != null || serviceIds != null;
        var slot = moving ? moved(stored, changes, serviceIds)
                : new Slot(stored.start(), stored.end(), stored.professional()
                        .id(), stored.services());
        var notes = changes.notes() != null ? AuxVisitFieldsReader.notes(changes.notes(), VisitStructs.NOTES_MAX)
                : stored.notes();
        this.repos.visits()
                .update(AuxVisitRows.recordProjection()
                        .withId(stored.id())
                        .withUnit(stored.unit())
                        .withPet(stored.pet())
                        .withServices(slot.lines())
                        .withProfessional(new User().withId(slot.professionalId()))
                        .withStart(slot.start())
                        .withEnd(slot.end())
                        .withStatus(stored.status())
                        .withNotes(notes)
                        .withEvents(eventsOf(stored, slot.start(), this.user.userId())), stored,
                        AuxVisitRows
                                .recordProjection());
        return new AuxVisitLookup(this.repos).row(stored.id());
    }

    /** The visit's events, and one more when it moved in time: from when to when, by whom. */
    private List<VisitEvent> eventsOf(Visit stored, LocalDateTime start, long userId) {
        var events = new ArrayList<>(stored.events());
        if (!Objects.equals(start, stored.start())) {
            events.add(new VisitEvent()
                    .withAt(LocalDateTime.now(this.context.clock())
                            .truncatedTo(ChronoUnit.MINUTES))
                    .withStatus(stored.status())
                    .withUser(new User().withId(userId))
                    .withNoteTexts(movedNote(stored.start(), start)));
        }
        return events;
    }

    /** Where a visit is: when, with whom, doing what. */
    private record Slot(LocalDateTime start, LocalDateTime end, Long professionalId, List<VisitService> lines) {
    }

    /**
     * The visit moved by the changes: a new start, professional or services, the slot checked free; only a visit not
     * started yet moves.
     */
    private Slot moved(Visit stored, VisitChanges changes, List<Long> serviceIds) {
        if (stored.status() != VisitStatus.SCHEDULED && stored.status() != VisitStatus.CONFIRMED) {
            throw new ApiException(VisitStructs.Error.MOVE_STATUS);
        }
        var start = changes.start() != null ? AuxVisitFieldsReader.start(changes.start()) : stored.start();
        var professionalId = changes.professionalId() != null ? changes.professionalId()
                : stored.professional()
                        .id();
        var ids = serviceIds != null ? serviceIds
                : stored.services()
                        .stream()
                        .map(line -> line.service()
                                .id())
                        .toList();
        var services = new AuxVisitFieldsReader(this.repos).services(ids);
        var end = new AuxSlotCheck(this.repos).checkSlot(stored.unit()
                .id(), services, new AuxVisitLookup(this.repos).professional(professionalId), start, stored.id());
        var lines = new ArrayList<VisitService>();
        for (var service : services) {
            lines.add(new VisitService().withService(new Service().withId(service.id())));
        }
        return new Slot(start, end, professionalId, lines);
    }

    /** The rescheduling's note, in every language. */
    static TranslatedText movedNote(LocalDateTime before, LocalDateTime after) {
        var from = AuxVisitRows.MINUTE.format(before)
                .replace('T', ' ');
        var to = AuxVisitRows.MINUTE.format(after)
                .replace('T', ' ');
        var note = Messages.scheduleMovedNote(from, to);
        return new TranslatedText(note.in(Language.EN_US.tag()), note.in(Language.PT_BR.tag()), note.in(Language.IT_IT
                .tag()));
    }
}

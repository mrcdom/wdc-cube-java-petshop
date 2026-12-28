package br.com.wdc.petshop.api.impl.visit;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.visit.VisitStructs;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;
import br.com.wdc.petshop.api.visit.VisitUpdate;
import br.com.wdc.petshop.domain.TranslatedText;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.visit.VisitEvent;
import br.com.wdc.petshop.domain.visit.VisitRepository;
import br.com.wdc.petshop.domain.visit.VisitService;
import br.com.wdc.petshop.domain.visit.VisitStatus;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.i18n.PetshopMessages.Language;

/**
 * Reschedules a visit or saves its notes: only the fields given. A new start, professional or services are checked as
 * a booking's (the visit's own time aside), and only a scheduled or confirmed visit moves. A new start goes into the
 * timeline, its note written in the three languages.
 */
public final class VisitUpdateImpl implements ApiImpl<VisitUpdate, VisitRow> {

    @Override
    public VisitRow run(VisitUpdate action, ApiContext context) {
        var user = context.requireUser();
        var changes = action.changes();
        if (changes == null) {
            throw new InvalidRequestException("changes: the start, the professional, the services or the notes");
        }
        var ambient = PetshopAmbients.of(context);
        var stored = new AuxVisitLookup(ambient).find(action.visitId());
        var serviceIds = changes.serviceIds() == null || changes.serviceIds()
                .isEmpty() ? null : changes.serviceIds();
        var moving = changes.start() != null || changes.professionalId() != null || serviceIds != null;
        var start = stored.start();
        var end = stored.end();
        var professionalId = stored.professional()
                .id();
        var lines = stored.services();
        if (moving) {
            if (stored.status() != VisitStatus.SCHEDULED && stored.status() != VisitStatus.CONFIRMED) {
                throw new ApiException(VisitStructs.Error.MOVE_STATUS);
            }
            start = changes.start() != null ? AuxVisitFieldsReader.start(changes.start()) : start;
            professionalId = changes.professionalId() != null ? changes.professionalId() : professionalId;
            var ids = serviceIds != null ? serviceIds
                    : stored.services()
                            .stream()
                            .map(line -> line.service()
                                    .id())
                            .toList();
            var services = new AuxVisitFieldsReader(ambient).services(ids);
            end = new AuxSlotCheck(ambient).checkSlot(stored.unit()
                    .id(), services, new AuxVisitLookup(ambient).professional(professionalId), start, stored.id());
            lines = new ArrayList<>();
            for (var service : services) {
                lines.add(new VisitService().withService(new Service().withId(service.id())));
            }
        }
        var notes = changes.notes() != null ? AuxVisitFieldsReader.notes(changes.notes(), VisitStructs.NOTES_MAX)
                : stored.notes();
        var events = new ArrayList<>(stored.events());
        if (!Objects.equals(start, stored.start())) {
            events.add(new VisitEvent().withAt(LocalDateTime.now(context.clock())
                    .truncatedTo(ChronoUnit.MINUTES))
                    .withStatus(stored.status())
                    .withUser(new User().withId(user.userId()))
                    .withNoteTexts(movedNote(stored.start(), start)));
        }
        VisitRepository.BEAN.get()
                .with(ambient)
                .update(AuxVisitRows.recordProjection()
                        .withId(stored.id())
                        .withUnit(stored.unit())
                        .withPet(stored.pet())
                        .withServices(lines)
                        .withProfessional(new User().withId(professionalId))
                        .withStart(start)
                        .withEnd(end)
                        .withStatus(stored.status())
                        .withNotes(notes)
                        .withEvents(events), stored, AuxVisitRows.recordProjection());
        return new AuxVisitLookup(ambient).row(stored.id());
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

package br.com.wdc.petshop.api.impl.pet;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.api.pet.PetStructs.VaccineFields;
import br.com.wdc.petshop.api.pet.PetStructs.VaccineRow;
import br.com.wdc.petshop.api.pet.VaccineReplace;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetRepository;
import br.com.wdc.petshop.domain.vaccine.Vaccine;
import br.com.wdc.petshop.domain.vaccine.VaccineCriteria;
import br.com.wdc.petshop.domain.vaccine.VaccineRepository;

/**
 * Replaces a pet's vaccines: the whole list checked before anything is written (each of the pet's, a name, a day, a
 * next dose not before it); those without a key are new, the missing ones go.
 */
public final class VaccineReplaceImpl implements ApiImpl<VaccineReplace, List<VaccineRow>> {

    @Override
    public List<VaccineRow> run(VaccineReplace action, ApiContext context) {
        context.requireRole(VaccineReplace.ROLES);
        var ambient = PetshopAmbients.of(context);
        var petId = PetRows.require(PetRepository.BEAN.get()
                .with(ambient), action.petId());
        var vaccines = VaccineRepository.BEAN.get()
                .with(ambient);
        var current = new HashMap<Long, Vaccine>();
        for (var vaccine : vaccines.fetch(new VaccineCriteria().withPetId(petId), 0, VaccineRows.MOST)) {
            current.put(vaccine.id(), vaccine);
        }
        var items = new ArrayList<Vaccine>();
        for (var fields : action.vaccines() == null ? List.<VaccineFields>of() : action.vaccines()) {
            items.add(read(fields, petId, current));
        }
        var kept = new HashSet<Long>();
        items.forEach(item -> {
            if (item.id() != null) {
                kept.add(item.id());
            }
        });
        var dropped = current.keySet()
                .stream()
                .filter(id -> !kept.contains(id))
                .toList();
        if (!dropped.isEmpty()) {
            vaccines.delete(new VaccineCriteria().vaccineId()
                    .in(dropped));
        }
        for (var item : items) {
            if (item.id() == null) {
                vaccines.insert(item);
            } else {
                vaccines.update(item, current.get(item.id()), vaccines.newProjection());
            }
        }
        return VaccineRows.of(vaccines, petId);
    }

    private static Vaccine read(VaccineFields fields, long petId, Map<Long, Vaccine> current) {
        if (fields == null) {
            throw new ApiException(PetStructs.Error.INVALID_VACCINE);
        }
        if (fields.id() != null && !current.containsKey(fields.id())) {
            throw new ApiException(PetStructs.Error.VACCINE_NOT_OF_PET, Map.of("id", String.valueOf(fields.id())));
        }
        var name = fields.name() == null ? "" : fields.name()
                .strip();
        var batch = fields.batch() == null ? "" : fields.batch()
                .strip();
        var date = PetFieldsReader.day(fields.date(), PetStructs.Error.INVALID_VACCINE);
        if (name.isEmpty() || name.length() > 60 || batch.length() > 30 || date == null) {
            throw new ApiException(PetStructs.Error.INVALID_VACCINE);
        }
        var next = PetFieldsReader.day(fields.next(), PetStructs.Error.INVALID_VACCINE);
        if (next != null && next.isBefore(date)) {
            throw new ApiException(PetStructs.Error.VACCINE_NEXT_BEFORE);
        }
        return new Vaccine().withId(fields.id())
                .withPet(new Pet().withId(petId))
                .withName(name)
                .withDate(date)
                .withBatch(batch)
                .withNext(next);
    }
}

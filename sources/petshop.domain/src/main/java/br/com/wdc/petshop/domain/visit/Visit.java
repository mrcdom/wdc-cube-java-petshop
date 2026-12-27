package br.com.wdc.petshop.domain.visit;

import java.time.LocalDateTime;
import java.util.List;

import br.com.wdc.framework.commons.serialization.KeyedEntity;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.user.User;

/** A visit of the schedule: a pet, at a unit, with a professional, for one or more services. */
public class Visit implements KeyedEntity {

    private Long id;

    public Long id() {
        return id;
    }

    public Visit withId(Long id) {
        this.id = id;
        return this;
    }

    /** By key. */
    private Unit unit;

    public Unit unit() {
        return unit;
    }

    public Visit withUnit(Unit unit) {
        this.unit = unit;
        return this;
    }

    /** By key. */
    private Pet pet;

    public Pet pet() {
        return pet;
    }

    public Visit withPet(Pet pet) {
        this.pet = pet;
        return this;
    }

    /** Its services, in order (owned: written with the visit). */
    private List<VisitService> services;

    public List<VisitService> services() {
        return services;
    }

    public Visit withServices(List<VisitService> services) {
        this.services = services;
        return this;
    }

    /** Who serves it, by key. */
    private User professional;

    public User professional() {
        return professional;
    }

    public Visit withProfessional(User professional) {
        this.professional = professional;
        return this;
    }

    /** The store's wall clock. */
    private LocalDateTime start;

    public LocalDateTime start() {
        return start;
    }

    public Visit withStart(LocalDateTime start) {
        this.start = start;
        return this;
    }

    private LocalDateTime end;

    public LocalDateTime end() {
        return end;
    }

    public Visit withEnd(LocalDateTime end) {
        this.end = end;
        return this;
    }

    private VisitStatus status;

    public VisitStatus status() {
        return status;
    }

    public Visit withStatus(VisitStatus status) {
        this.status = status;
        return this;
    }

    /** Translated. */
    private String notes;

    public String notes() {
        return notes;
    }

    public Visit withNotes(String notes) {
        this.notes = notes;
        return this;
    }

    /** Its timeline, in order (owned: it only grows). */
    private List<VisitEvent> events;

    public List<VisitEvent> events() {
        return events;
    }

    public Visit withEvents(List<VisitEvent> events) {
        this.events = events;
        return this;
    }

    @Override
    public Long key() {
        return id;
    }
}

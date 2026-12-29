package br.com.wdc.petshop.domain.visit;

import java.time.LocalDateTime;

import br.com.wdc.petshop.domain.TranslatedText;
import br.com.wdc.petshop.domain.user.User;

/** A change of a visit's status: a child of the visit, written with it. */
public class VisitEvent {

    private Visit visit;

    public Visit visit() {
        return visit;
    }

    public VisitEvent withVisit(Visit visit) {
        this.visit = visit;
        return this;
    }

    /** Its place in the timeline, from 1. */
    private Integer position;

    public Integer position() {
        return position;
    }

    public VisitEvent withPosition(Integer position) {
        this.position = position;
        return this;
    }

    private LocalDateTime at;

    public LocalDateTime at() {
        return at;
    }

    public VisitEvent withAt(LocalDateTime at) {
        this.at = at;
        return this;
    }

    private VisitStatus status;

    public VisitStatus status() {
        return status;
    }

    public VisitEvent withStatus(VisitStatus status) {
        this.status = status;
        return this;
    }

    /** Who changed it, by key. */
    private User user;

    public User user() {
        return user;
    }

    public VisitEvent withUser(User user) {
        this.user = user;
        return this;
    }

    /** Translated. */
    private String note;

    public String note() {
        return note;
    }

    public VisitEvent withNote(String note) {
        this.note = note;
        return this;
    }

    /**
     * Write only: a note the application wrote in every language (a rescheduling's). A new event with it writes the
     * three columns, and ignores {@code note}; it is never read back.
     */
    private TranslatedText noteTexts;

    public TranslatedText noteTexts() {
        return noteTexts;
    }

    public VisitEvent withNoteTexts(TranslatedText noteTexts) {
        this.noteTexts = noteTexts;
        return this;
    }
}

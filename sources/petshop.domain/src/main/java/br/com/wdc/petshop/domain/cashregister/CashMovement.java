package br.com.wdc.petshop.domain.cashregister;

import java.time.LocalDateTime;

import br.com.wdc.petshop.domain.TranslatedText;

/** A withdrawal or a top-up of a cash register: a child of the register, written with it. */
public class CashMovement {

    private CashRegister cashRegister;

    public CashRegister cashRegister() {
        return cashRegister;
    }

    public CashMovement withCashRegister(CashRegister cashRegister) {
        this.cashRegister = cashRegister;
        return this;
    }

    /** Its place in the list, from 1. */
    private Integer position;

    public Integer position() {
        return position;
    }

    public CashMovement withPosition(Integer position) {
        this.position = position;
        return this;
    }

    private CashMovementKind kind;

    public CashMovementKind kind() {
        return kind;
    }

    public CashMovement withKind(CashMovementKind kind) {
        this.kind = kind;
        return this;
    }

    /** In cents. */
    private Integer amount;

    public Integer amount() {
        return amount;
    }

    public CashMovement withAmount(Integer amount) {
        this.amount = amount;
        return this;
    }

    private LocalDateTime at;

    public LocalDateTime at() {
        return at;
    }

    public CashMovement withAt(LocalDateTime at) {
        this.at = at;
        return this;
    }

    /** Translated. */
    private String note;

    public String note() {
        return note;
    }

    public CashMovement withNote(String note) {
        this.note = note;
        return this;
    }

    /**
     * Write only: a note the application wrote in every language. A new movement with it writes the three columns, and
     * ignores {@code note}; it is never read back.
     */
    private TranslatedText noteTexts;

    public TranslatedText noteTexts() {
        return noteTexts;
    }

    public CashMovement withNoteTexts(TranslatedText noteTexts) {
        this.noteTexts = noteTexts;
        return this;
    }
}

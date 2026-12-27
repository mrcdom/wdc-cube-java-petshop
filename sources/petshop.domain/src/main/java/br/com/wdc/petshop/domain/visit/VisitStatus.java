package br.com.wdc.petshop.domain.visit;

/** A visit's status, in the order a visit goes through them; or cancelled. */
public enum VisitStatus {
    SCHEDULED,
    CONFIRMED,
    IN_PROGRESS,
    READY,
    PICKED_UP,
    CANCELLED
}

package br.com.wdc.petshop.domain.cashregister;

/** What a cash movement does to the drawer. */
public enum CashMovementKind {
    /** Takes money out (a deposit to the safe). */
    WITHDRAWAL,
    /** Puts money in (a change fund). */
    TOP_UP
}

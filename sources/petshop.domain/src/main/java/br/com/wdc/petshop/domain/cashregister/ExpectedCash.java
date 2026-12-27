package br.com.wdc.petshop.domain.cashregister;

/** The cash a register's drawer should hold. */
public final class ExpectedCash {

    private ExpectedCash() {
    }

    /** The opening, plus the cash the sales brought in, plus the top-ups, less the withdrawals. */
    public static int of(CashRegister register, int cashIn) {
        var total = register.opening() + cashIn;
        if (register.movements() != null) {
            for (var movement : register.movements()) {
                total += movement.kind() == CashMovementKind.TOP_UP ? movement.amount() : -movement.amount();
            }
        }
        return total;
    }
}

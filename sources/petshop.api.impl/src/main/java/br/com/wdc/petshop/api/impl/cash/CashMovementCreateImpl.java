package br.com.wdc.petshop.api.impl.cash;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.api.cash.CashMovementCreate.NewMovement;
import br.com.wdc.petshop.api.cash.CashMovementCreate;
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;
import br.com.wdc.petshop.api.cash.CashStructs;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.domain.cashregister.CashMovement;
import br.com.wdc.petshop.domain.cashregister.CashMovementKind;
import br.com.wdc.petshop.domain.cashregister.CashRegister;

/** A withdrawal (up to the cash expected) or a top-up of an open register's cash. */
public final class CashMovementCreateImpl implements ApiCall<CashMovementCreate, CashSummary> {

    /** The longest note. */
    static final int MAX_NOTE = 200;

    private final ApiContext context;

    private final Repos repos;

    CashMovementCreateImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public CashSummary run(CashMovementCreate action) {
        this.context.requireRole(CashMovementCreate.ROLES);
        var register = new AuxCashLookup(this.context).find(action.registerId());
        if (register.closing() != null) {
            throw new ApiException(CashStructs.Error.ALREADY_CLOSED);
        }
        var movements = new ArrayList<CashMovement>();
        for (var movement : register.movements()) {
            movements.add(new CashMovement()
                    .withKind(movement.kind())
                    .withAmount(movement.amount())
                    .withAt(movement.at())
                    .withNote(movement.note()));
        }
        movements.add(movementOf(action.movement(), register));
        var registers = this.repos.cashRegisters();
        registers.update(new CashRegister()
                .withId(register.id())
                .withMovements(List.copyOf(movements)), register,
                new CashRegister().withMovements(AuxCashRows.movementsProjection()));
        return AuxCashRows.summaryOf(registers.fetchById(register.id(), AuxCashRows.projection()));
    }

    /** The movement asked, now: a kind, an amount in range (a withdrawal up to what the drawer holds), a short note. */
    private CashMovement movementOf(NewMovement fields, CashRegister register) {
        if (fields == null || fields.kind() == null) {
            throw new InvalidRequestException("kind: WITHDRAWAL or TOP_UP");
        }
        var kind = Codes.as(CashMovementKind.class, fields.kind());
        var amount = fields.amount();
        if (amount == null || amount < 1 || amount > CashRegisterCreateImpl.MAX_AMOUNT) {
            throw new ApiException(CashStructs.Error.INVALID_AMOUNT);
        }
        if (kind == CashMovementKind.WITHDRAWAL && amount > AuxCashRows.summaryOf(register)
                .expected()) {
            throw new ApiException(CashStructs.Error.WITHDRAWAL_TOO_HIGH);
        }
        var note = fields.note() == null ? ""
                : fields.note()
                        .strip();
        if (note.length() > MAX_NOTE) {
            throw new InvalidRequestException("note: up to " + MAX_NOTE + " letters");
        }
        return new CashMovement()
                .withKind(kind)
                .withAmount(amount)
                .withAt(LocalDateTime.now(this.context.clock())
                        .truncatedTo(ChronoUnit.SECONDS))
                .withNote(note);
    }
}

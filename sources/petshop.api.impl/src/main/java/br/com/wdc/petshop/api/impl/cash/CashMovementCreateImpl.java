package br.com.wdc.petshop.api.impl.cash;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.api.cash.CashMovementCreate;
import br.com.wdc.petshop.api.cash.CashStructs;
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.domain.cashregister.CashMovement;
import br.com.wdc.petshop.domain.cashregister.CashMovementKind;
import br.com.wdc.petshop.domain.cashregister.CashRegister;
import br.com.wdc.petshop.domain.cashregister.CashRegisterRepository;

/** A withdrawal (up to the cash expected) or a top-up of an open register's cash. */
public final class CashMovementCreateImpl implements ApiImpl<CashMovementCreate, CashSummary> {

    /** The longest note. */
    static final int MAX_NOTE = 200;

    @Override
    public CashSummary run(CashMovementCreate action, ApiContext context) {
        context.requireRole(CashMovementCreate.ROLES);
        var registers = CashRegisterRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var register = new AuxCashLookup(context).find(action.registerId());
        if (register.closing() != null) {
            throw new ApiException(CashStructs.Error.ALREADY_CLOSED);
        }
        var fields = action.movement();
        if (fields == null || fields.kind() == null || !CashStructs.MOVEMENT_KINDS.contains(fields.kind())) {
            throw new InvalidRequestException("kind: WITHDRAWAL or TOP_UP");
        }
        var kind = CashMovementKind.valueOf(fields.kind());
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
        var movements = new ArrayList<CashMovement>();
        for (var movement : register.movements()) {
            movements.add(new CashMovement().withKind(movement.kind())
                    .withAmount(movement.amount())
                    .withAt(movement.at())
                    .withNote(movement.note()));
        }
        movements.add(new CashMovement().withKind(kind)
                .withAmount(amount)
                .withAt(LocalDateTime.now(context.clock())
                        .truncatedTo(ChronoUnit.SECONDS))
                .withNote(note));
        registers.update(new CashRegister().withId(register.id())
                .withMovements(java.util.List.copyOf(movements)), register,
                new CashRegister().withMovements(AuxCashRows
                        .movementsProjection()));
        return AuxCashRows.summaryOf(registers.fetchById(register.id(), AuxCashRows.projection()));
    }
}

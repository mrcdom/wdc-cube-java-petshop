package br.com.wdc.petshop.presentation.presenter.restricted.cash;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;

/**
 * The section {@code cash}: the day whose register shows (today, out of the address), and the register itself, the
 * owner its dialogs read the register from and tell of a change.
 */
public class CashKeys extends RestrictedKeys {

    public static final String PREFIX = "cx";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("cash", CashPresenter::new);

    private static final class P {
        static final String DATE = PREFIX + "-date";
    }

    private static final class A {
        /** The register, the owner its dialogs tell of a change. */
        static final String OWNER = PREFIX + "-owner";
    }

    public CashKeys(PetshopApplication app) {
        this(app, null);
    }

    public CashKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    protected CashKeys(PetshopApplication app, CubeIntent intent, CubePlace place) {
        super(app, intent, place);
    }

    /** A day before today; {@code null}: today (the future, an edited address, counts as today). */
    public LocalDate date() {
        var text = intent().getParameterAsString(P.DATE, null);
        if (text == null) {
            return null;
        }
        try {
            var day = LocalDate.parse(text);
            return day.isBefore(LocalDate.now()) ? day : null;
        } catch (DateTimeParseException wrong) {
            return null;
        }
    }

    public CashKeys withDate(LocalDate date) {
        intent().setParameter(P.DATE, date == null || !date.isBefore(LocalDate.now()) ? null : date.toString());
        return this;
    }

    /** The register, owner of the dialogs below it, while it is on the path. */
    public CashPresenter owner() {
        return (CashPresenter) intent().getAttribute(A.OWNER);
    }

    public CashKeys withOwner(CashPresenter owner) {
        intent().setAttribute(A.OWNER, owner);
        return this;
    }
}

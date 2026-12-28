package br.com.wdc.petshop.presentation.presenter.restricted.cash.closing;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.CashKeys;

/** The closing of today's register, in steps (count, check, discrepancy, confirmation), in a dialog over it. */
public class CashClosingKeys extends CashKeys {

    public static final String PREFIX = "cz";

    public static final CubePlace PLACE = CashKeys.PLACE.child("cash-closing", CashClosingPresenter::new);

    /** How many steps there are. */
    public static final int STEPS = 4;

    private static final class P {
        static final String STEP = PREFIX + "-step";
    }

    public CashClosingKeys(PetshopApplication app) {
        this(app, null);
    }

    public CashClosingKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    /** The step, 1 to {@link #STEPS}; the first stays out of the address. */
    public int step() {
        var step = intent().getParameterAsInteger(P.STEP, null);
        return step != null && step >= 1 && step <= STEPS ? step : 1;
    }

    public CashClosingKeys withStep(int step) {
        intent().setParameter(P.STEP, step > 1 ? Integer.valueOf(step) : null);
        return this;
    }
}

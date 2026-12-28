package br.com.wdc.petshop.presentation.presenter.restricted.cash.withdrawal;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.CashKeys;

/** A withdrawal or a top-up of today's register, in a dialog over it. */
public class CashWithdrawalKeys extends CashKeys {

    public static final String PREFIX = "cy";

    public static final CubePlace PLACE = CashKeys.PLACE.child("cash-withdrawal", CashWithdrawalPresenter::new);

    public CashWithdrawalKeys(PetshopApplication app) {
        this(app, null);
    }

    public CashWithdrawalKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }
}

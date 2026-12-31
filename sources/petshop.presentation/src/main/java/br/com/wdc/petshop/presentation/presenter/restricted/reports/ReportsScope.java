package br.com.wdc.petshop.presentation.presenter.restricted.reports;

import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;

/** The reports ({@link ReportsPresenter}): the tab on show and its scope, the period picker, the unit. */
public class ReportsScope extends Scope {

    public static final String CLASS_ID = "d88aa1ad0e04";

    /** The tab on show. */
    public final Prop<ReportTab> tab = prop("tab", ReportTab.SALES);

    /** The tab on show. */
    public final Prop<Scope> body = prop("body");

    public final Prop<Scope> periodPicker = prop("periodPicker");

    /** The unit of the numbers; empty for every one of the user's. */
    public final Prop<String> unitName = prop("unitName", "");

    public final EventOf<ReportTab> onSelectTab = eventOf(1, FormParam.asEnum("p.tab", ReportTab.class));
}

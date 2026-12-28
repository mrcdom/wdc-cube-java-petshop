package br.com.wdc.petshop.presentation.presenter.restricted.reports;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/** A tab of a tree: the revenue over the catalog, the top products, the stock's value, the pets. */
public class TreeReportScope extends Scope {

    public static final String CLASS_ID = "d08c17927d53";

    public final Prop<Boolean> loading = prop(true);

    /** The first load came: the next ones do not take the charts away. */
    public final Prop<Boolean> ready = prop(false);

    /** Why the last load failed. */
    public final ErrorProp<Message> error = errorProp();

    public final Event onRetry = event(1);

    /** catalog, top, stock or pets: which tree, and which chart the view draws. */
    public final Prop<String> kind = prop("catalog");

    public final Prop<ChartNode> tree = prop();


}

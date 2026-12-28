package br.com.wdc.petshop.presentation.presenter.restricted.dashboard;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.component.periodpicker.Period;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;

/**
 * The section {@code dashboard}: the period of its figures, and the cards the reader stacked, in their order (a link
 * opens the same dashboard). Without the parameter, every card; {@code -}: none.
 */
public class DashboardKeys extends RestrictedKeys {

    public static final String PREFIX = "pn";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("dashboard", DashboardPresenter::new);

    /** The cards, in the order of the "Add card" menu: every one, by default. */
    public static final List<String> CARDS = List.of("schedule", "sales", "goals", "campaigns", "products", "alerts");

    public static final Period DEFAULT_PERIOD = Period.DAYS30;

    /** No card: the parameter's absence is the default. */
    static final String NONE = "-";

    private static final class P {
        static final String PERIOD = PREFIX + "-period";
        static final String CARDS = PREFIX + "-cards";
    }

    public DashboardKeys(PetshopApplication app) {
        this(app, null);
    }

    public DashboardKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    public Period period() {
        var period = Period.of(intent().getParameterAsString(P.PERIOD, null));
        return period == null ? DEFAULT_PERIOD : period;
    }

    public DashboardKeys withPeriod(Period period) {
        intent().setParameter(P.PERIOD, period == null || period == DEFAULT_PERIOD ? null : period.code());
        return this;
    }

    /** The known ones, without repeats, in the order asked. */
    public List<String> cards() {
        var text = intent().getParameterAsString(P.CARDS, null);
        if (text == null) {
            return CARDS;
        }
        if (NONE.equals(text)) {
            return List.of();
        }
        var known = new LinkedHashSet<String>();
        for (var code : text.split(",")) {
            if (CARDS.contains(code.trim())) {
                known.add(code.trim());
            }
        }
        return known.isEmpty() ? CARDS : List.copyOf(new ArrayList<>(known));
    }

    public DashboardKeys withCards(List<String> cards) {
        intent().setParameter(P.CARDS, cards == null || cards.equals(CARDS) ? null
                : cards.isEmpty() ? NONE : String.join(",", cards));
        return this;
    }
}

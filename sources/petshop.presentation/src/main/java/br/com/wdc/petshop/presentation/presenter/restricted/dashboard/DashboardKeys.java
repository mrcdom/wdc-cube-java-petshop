package br.com.wdc.petshop.presentation.presenter.restricted.dashboard;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

import br.com.wdc.framework.commons.lang.Coded;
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

    /** The cards by default: every one, in the order of the "Add card" menu. */
    public static final List<DashboardCardKind> CARDS = List.of(DashboardCardKind.values());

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
        return intent().getParameterAsEnum(P.PERIOD, Period.class, DEFAULT_PERIOD);
    }

    public DashboardKeys withPeriod(Period period) {
        intent().setParameter(P.PERIOD, period == DEFAULT_PERIOD ? null : period);
        return this;
    }

    /** The known ones, without repeats, in the order asked. */
    public List<DashboardCardKind> cards() {
        var text = intent().getParameterAsString(P.CARDS, null);
        if (text == null) {
            return CARDS;
        }
        if (NONE.equals(text)) {
            return List.of();
        }
        var known = new LinkedHashSet<DashboardCardKind>();
        for (var code : text.split(",")) {
            var card = Coded.of(DashboardCardKind.values(), code);
            if (card != null) {
                known.add(card);
            }
        }
        return known.isEmpty() ? CARDS : List.copyOf(new ArrayList<>(known));
    }

    public DashboardKeys withCards(List<DashboardCardKind> cards) {
        intent().setParameter(P.CARDS, cardsText(cards));
        return this;
    }

    /** The cards as the address writes them: none for the usual ones, NONE for an empty board. */
    private static String cardsText(List<DashboardCardKind> cards) {
        if (cards == null || cards.equals(CARDS)) {
            return null;
        }
        return cards.isEmpty() ? NONE
                : String.join(",", cards.stream()
                        .map(Coded::codeOf)
                        .toList());
    }
}

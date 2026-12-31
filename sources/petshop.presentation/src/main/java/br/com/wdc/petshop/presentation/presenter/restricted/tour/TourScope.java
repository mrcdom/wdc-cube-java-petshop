package br.com.wdc.petshop.presentation.presenter.restricted.tour;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;

/**
 * What the tour draws ({@link TourPresenter}): the page on show and how many there are. The view words each page by its
 * number ({@code tour.p<n>.title}, {@code tour.p<n>.a}, ...) and draws its icon and color.
 */
public class TourScope extends Scope {

    public static final String CLASS_ID = "a8c35f02e7d1";

    /** How many pages the tour has. */
    public static final int PAGE_COUNT = 6;

    /** The page on show, from 1. */
    public final Prop<Integer> page = prop("page", 1);

    public final Prop<Integer> pageCount = prop("pageCount", PAGE_COUNT);

    /** Goes to a page, from 1. */
    public final EventOf<Integer> onPage = eventOf(1, FormParam.asInt("p.page"));

    /** Closes the tour: the screen behind stays. */
    public final Event onClose = event(2);
}

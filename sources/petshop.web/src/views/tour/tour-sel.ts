/** The CSS selectors of the tour module: its views take their classes from here, never from the scss. */
import GlobalSel from "@root/global-sel"

import "./tour.scss"

const TourSel = {
  ...GlobalSel,

  tour: "ps-tour",
  dot: "ps-tour__dot",
  dotCurrent: "ps-tour__dot--current",
  dots: "ps-tour__dots",
  tourIcon: "ps-tour__icon",
  nav: "ps-tour__nav",
  tourPage: "ps-tour__page",
  title: "ps-tour__title",
} as const

export default TourSel

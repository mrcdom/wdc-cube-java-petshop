/** The CSS selectors of the UI kit's calendar: spread into the global ones. */
import "./mini-calendar.scss"

const CalendarSel = {
  calendar: "ps-calendar",
  calendarDay: "ps-calendar__day",
  calendarDayHl: "ps-calendar__day--hl",
  calendarGrid: "ps-calendar__grid",
  calendarHead: "ps-calendar__head",
  calendarTitle: "ps-calendar__title",
  calendarWd: "ps-calendar__wd",
} as const

export default CalendarSel

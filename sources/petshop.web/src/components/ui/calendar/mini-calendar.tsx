// Month mini calendar on top of Kobalte"s Calendar: month navigation, keyboard, names in the interface language and
// accessibility come from it. The picked date comes from outside (from the address) and the pick goes back through
// onPick, in ISO.
import type { JSX } from "@solidjs/web"
import { Calendar } from "@kobalte/core/calendar"
import { createSignal, Show, type Element } from "solid-js"
import { Icon } from "../icon/icon"
import { LANGUAGE, t } from "@root/i18n"
import Sel from "@root/global-sel"

const pad = (n: number) => String(n).padStart(2, "0")
/** `yyyy-mm-dd` of the local date. */
const isoOf = (date: Date) => `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
/** Local `Date` (noon, far from daylight-saving switches) of a `yyyy-mm-dd`. */
const dateOf = (iso: string) => {
  const [y, m, d] = iso.split("-").map(Number) as [number, number, number]
  return new Date(y, m - 1, d, 12)
}

export type CalendarProps = {
  /** Picked date (`yyyy-mm-dd`); empty, none. */
  value: string
  /** Today (`yyyy-mm-dd`); Kobalte already highlights the clock"s today, this one only opens the right month with no pick. */
  today?: string
  /** Dates highlighted besides the picked one (the week, in the week view; the holidays). */
  highlight?: (iso: string) => boolean
  onPick: (iso: string) => void
  class?: JSX.ClassValue
}

/** The mini calendar. */
export function MiniCalendar(props: CalendarProps): Element {
  // the month in focus: the one the arrows picked, valid only while the outside date stays the same
  const [nav, setNav] = createSignal<{ for: string; date: Date } | undefined>()
  const focused = () => (nav()?.for === props.value ? nav()!.date : dateOf(props.value || props.today || isoOf(new Date())))
  return (
    <Calendar
      class={[Sel.calendar, props.class]}
      selectionMode="single"
      locale={LANGUAGE}
      value={props.value ? dateOf(props.value) : null}
      focusedValue={focused()}
      onFocusChange={(date: Date) => setNav({ for: props.value, date })}
      onChange={(date) => date && props.onPick(isoOf(date))}
    >
      <Calendar.Header class={Sel.calendarHead}>
        <Calendar.PrevTrigger class={Sel.iconBtn} aria-label={t("components.ui.previousMonth")}>
          <Icon name="chevron-left" size={16} />
        </Calendar.PrevTrigger>
        <Calendar.Heading class={Sel.calendarTitle} />
        <Calendar.NextTrigger class={Sel.iconBtn} aria-label={t("components.ui.nextMonth")}>
          <Icon name="chevron-right" size={16} />
        </Calendar.NextTrigger>
      </Calendar.Header>
      <Calendar.Body>
        <Calendar.Grid class={Sel.calendarGrid} weekDayFormat="narrow">
          <Calendar.GridHeader>
            <Calendar.GridHeaderRow>{(weekDay) => <Calendar.GridHeaderCell class={Sel.calendarWd}>{weekDay()}</Calendar.GridHeaderCell>}</Calendar.GridHeaderRow>
          </Calendar.GridHeader>
          <Calendar.GridBody>
            {(weekIndex) => (
              <Calendar.GridBodyRow weekIndex={weekIndex()}>
                {(date) => (
                  <Calendar.GridBodyCell date={date()!}>
                    <Show when={date()}>
                      {(day) => <Calendar.GridBodyCellTrigger class={[Sel.calendarDay, props.highlight?.(isoOf(day())) && Sel.calendarDayHl]} />}
                    </Show>
                  </Calendar.GridBodyCell>
                )}
              </Calendar.GridBodyRow>
            )}
          </Calendar.GridBody>
        </Calendar.Grid>
      </Calendar.Body>
    </Calendar>
  )
}

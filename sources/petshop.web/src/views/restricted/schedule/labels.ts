// The schedule's words: the statuses and the verbs that lead to them, the teams, the profiles, and the dates
// (a day, a week, a column's day), by the pet shop's rule for a code's segment (IN_PROGRESS → inProgress).
import { LANGUAGE, type MessageKey, segmentOf, t } from "@root/i18n"
import { dateOf, dayMonth, dayRangeLabel, weekDays } from "@root/dates"
import Sel from "./schedule-sel"
import { VisitStatus } from "@root/generated/contract/br/com/wdc/petshop/api/visit/VisitStatus"

function wordOf(prefix: string, code: string | undefined): string {
  if (!code) return ""
  const key = `${prefix}.${segmentOf(code)}` as MessageKey
  const text = t(key)
  return text === key ? code : text
}

/** The statuses, in the order a visit goes through them; or cancelled. */
export const STATUSES = Object.values(VisitStatus)

/** A status: "Booked", "In progress", … */
export const statusLabel = (code: string | undefined) => wordOf("schedule.status", code)

/** The verb that leads to a status: "Confirm attendance", … */
export const actionLabel = (code: string | undefined) => wordOf("schedule.action", code)

/** A profile: "Veterinarian", … */
export const profileLabel = (code: string | undefined) => wordOf("profiles", code)

/** A team, by the profile that handles it: "veterinary", "grooming", "boarding". */
export const teamLabel = (code: string | undefined) => wordOf("schedule.team", code)

/** A status's code, as the pills and the cards know it: in_progress. */
const statusClass = (code: string | undefined) => (code ?? "scheduled").toLowerCase()

const PILLS: Record<string, string> = {
  scheduled: Sel.pillScheduled,
  confirmed: Sel.pillConfirmed,
  in_progress: Sel.pillInProgress,
  ready: Sel.pillReady,
  picked_up: Sel.pillPickedUp,
  cancelled: Sel.pillCancelled,
}
const CARD_STATUSES: Record<string, string> = { cancelled: Sel.statusCancelled, picked_up: Sel.statusPickedUp }

/** The pill's class of a status. */
export const pillClass = (code: string | undefined) => PILLS[statusClass(code)]

/** The class a visit's card takes from its status, if any (the cancelled and the picked up ones look apart). */
export const cardStatusClass = (code: string | undefined) => CARD_STATUSES[statusClass(code)]

const longDate = new Intl.DateTimeFormat(LANGUAGE, { weekday: "long", day: "numeric", month: "long", year: "numeric" })
const weekdayShort = new Intl.DateTimeFormat(LANGUAGE, { weekday: "short" })

/** "Friday, December 4, 2026". */
export const longDateLabel = (iso: string) => longDate.format(dateOf(iso))

/** "November 30 – December 6, 2026": the day's week, as the language writes a range. */
export function weekLabel(iso: string): string {
  const days = weekDays(iso)
  return dayRangeLabel(days[0]!, days[6]!)
}

/** "Fri 04/12": a week column's header. */
export function shortDayLabel(iso: string): string {
  const name = weekdayShort.format(dateOf(iso)).replace(".", "")
  return `${name.charAt(0).toUpperCase()}${name.slice(1)} ${dayMonth(iso)}`
}

/** "09:00 – 10:30" of a visit's start and end. */
export const rangeLabel = (start: string | undefined, end: string | undefined) =>
  `${(start ?? "").slice(11, 16)} – ${(end ?? "").slice(11, 16)}`

/** "04/12 09:00": a reminder's day and time. */
export const dayTimeLabel = (start: string | undefined) =>
  start ? `${start.slice(8, 10)}/${start.slice(5, 7)} ${start.slice(11, 16)}` : ""

// The schedule's words: the statuses and the verbs that lead to them, the teams, the profiles, and the dates
// (a day, a week, a column's day), by the pet shop's rule for a code's segment (IN_PROGRESS → inProgress).
import { LANGUAGE, t, type MessageKey } from "@root/i18n"
import { segmentOf } from "../customers/labels"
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

/** Local noon of a `YYYY-MM-DD`, far from daylight-saving switches. */
function dateOf(iso: string): Date {
  const [y, m, d] = iso.slice(0, 10).split("-").map(Number) as [number, number, number]
  return new Date(y, m - 1, d, 12)
}

/** `YYYY-MM-DD` of a local date. */
export function isoOf(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, "0")
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

/** Days added to a `YYYY-MM-DD`. */
export function addDays(iso: string, days: number): string {
  const date = dateOf(iso)
  date.setDate(date.getDate() + days)
  return isoOf(date)
}

/** The 7 days of the day's week, from Monday to Sunday. */
export function weekDays(iso: string): string[] {
  const weekday = (dateOf(iso).getDay() + 6) % 7
  const monday = addDays(iso, -weekday)
  return Array.from({ length: 7 }, (_, i) => addDays(monday, i))
}

const longDate = new Intl.DateTimeFormat(LANGUAGE, { weekday: "long", day: "numeric", month: "long", year: "numeric" })
const monthName = new Intl.DateTimeFormat(LANGUAGE, { month: "long" })
const weekdayShort = new Intl.DateTimeFormat(LANGUAGE, { weekday: "short" })
const dayMonth = new Intl.DateTimeFormat(LANGUAGE, { day: "2-digit", month: "2-digit" })

/** "Friday, December 4, 2026". */
export const longDateLabel = (iso: string) => longDate.format(dateOf(iso))

/** "November 30 – December 6, 2026": the day's week. */
export function weekLabel(iso: string): string {
  const days = weekDays(iso)
  const first = dateOf(days[0]!)
  const last = dateOf(days[6]!)
  const d1 = String(first.getDate())
  const d2 = String(last.getDate())
  const month1 = monthName.format(first)
  const month2 = monthName.format(last)
  if (first.getFullYear() !== last.getFullYear()) {
    return t("schedule.week.other", {
      d1,
      month1,
      year1: String(first.getFullYear()),
      d2,
      month2,
      year2: String(last.getFullYear()),
    })
  }
  if (first.getMonth() !== last.getMonth()) {
    return t("schedule.week.sameYear", { d1, month1, d2, month2, year: String(last.getFullYear()) })
  }
  return t("schedule.week.sameMonth", { d1, d2, month: month2, year: String(last.getFullYear()) })
}

/** "Fri 04/12": a week column's header. */
export function shortDayLabel(iso: string): string {
  const name = weekdayShort.format(dateOf(iso)).replace(".", "")
  return `${name.charAt(0).toUpperCase()}${name.slice(1)} ${dayMonth.format(dateOf(iso))}`
}

/** "09:00 – 10:30" of a visit's start and end. */
export const rangeLabel = (start: string | undefined, end: string | undefined) =>
  `${(start ?? "").slice(11, 16)} – ${(end ?? "").slice(11, 16)}`

/** "04/12 09:00": a reminder's day and time. */
export const dayTimeLabel = (start: string | undefined) =>
  start ? `${start.slice(8, 10)}/${start.slice(5, 7)} ${start.slice(11, 16)}` : ""

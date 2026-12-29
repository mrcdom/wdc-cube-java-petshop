// The days as the wire writes them (YYYY-MM-DD, a moment's first ten characters) and the local dates a view computes
// and draws with, in the shell's language.
import { LANGUAGE } from "@root/i18n"
import type { IsoDate } from "@root/generated/contract/iso"

const pad = (n: number) => String(n).padStart(2, "0")

/** The day of a local date, as the scopes carry it: always a real one. */
export function isoOf(date: Date): IsoDate {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}` as IsoDate
}

/** The local noon of a `YYYY-MM-DD` (or of a moment's day), far from daylight-saving switches. */
export function dateOf(iso: string): Date {
  const [y, m, d] = iso.slice(0, 10).split("-").map(Number) as [number, number, number]
  return new Date(y, m - 1, d, 12)
}

/** Today, `YYYY-MM-DD`, by the reader's clock. */
export function todayIso(now = new Date()): IsoDate {
  return isoOf(now)
}

/** Days added to a `YYYY-MM-DD`. */
export function addDays(iso: string, days: number): IsoDate {
  const date = dateOf(iso)
  date.setDate(date.getDate() + days)
  return isoOf(date)
}

/** The 7 days of the day's week, from Monday to Sunday. */
export function weekDays(iso: string): IsoDate[] {
  const weekday = (dateOf(iso).getDay() + 6) % 7
  const monday = addDays(iso, -weekday)
  return Array.from({ length: 7 }, (_, i) => addDays(monday, i))
}

const dayMonthFormat = new Intl.DateTimeFormat(LANGUAGE, { day: "2-digit", month: "2-digit" })

/** "04/12" of a `YYYY-MM-DD` (or of a moment), the language's way; empty for none. */
export function dayMonth(iso: string | undefined): string {
  return iso ? dayMonthFormat.format(dateOf(iso)) : ""
}

/** "04/12" of a moment in milliseconds (a chart's axis). */
export function dayMonthOf(time: number): string {
  return dayMonthFormat.format(time)
}

const longRange = new Intl.DateTimeFormat(LANGUAGE, { day: "numeric", month: "long", year: "numeric" })

/** "November 30 – December 6, 2026": two days as the language writes a range, the month or the year once if shared. */
export function dayRangeLabel(first: string, last: string): string {
  return longRange.formatRange(dateOf(first), dateOf(last))
}

// The cash register's words: a difference signed, and a day with its weekday.
import { LANGUAGE, t } from "@root/i18n"
import { formatDate, formatMoney } from "@root/format"
import Sel from "./cash-sel"

/** "+ R$ 5.00", "− R$ 12.30", "no difference"; empty for none. */
export function differenceLabel(cents: number | null | undefined): string {
  if (cents === null || cents === undefined) return ""
  if (cents === 0) return t("cash.noDifference")
  return `${cents > 0 ? "+" : "−"} ${formatMoney(Math.abs(cents))}`
}

/** The class of a difference: a shortage, a surplus, or none. */
export function differenceClass(cents: number | null | undefined): string | undefined {
  if (cents === null || cents === undefined || cents === 0) return undefined
  return cents < 0 ? Sel.amountMinus : Sel.amountPlus
}

const weekday = new Intl.DateTimeFormat(LANGUAGE, { weekday: "short" })

/** A day with its weekday: "Fri, 12/04/2026". */
export function dayLabel(iso: string | undefined): string {
  if (!iso) return ""
  const [y, m, d] = iso.slice(0, 10).split("-").map(Number) as [number, number, number]
  const day = weekday.format(new Date(y, m - 1, d, 12)).replace(/\.$/, "")
  return `${day}, ${formatDate(iso)}`
}

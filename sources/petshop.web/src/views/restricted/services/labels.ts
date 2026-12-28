// The words of the services' codes, by the pet shop's rule for a code's segment (BATH_GROOMING → bathGrooming), and
// a duration's ("1h 30min").
import { t, type MessageKey } from "@root/i18n"
import { segmentOf } from "../customers/labels"

function wordOf(prefix: string, code: string | undefined): string {
  if (!code) return ""
  const key = `${prefix}.${segmentOf(code)}` as MessageKey
  const text = t(key)
  return text === key ? code : text
}

/** A category of services: BATH, GROOMING, BATH_GROOMING, … */
export const categoryLabel = (code: string | undefined) => wordOf("services.category", code)

/** A size: S, M, L or XL. */
export const sizeLabel = (code: string | undefined) => wordOf("services.sizes", code)

/** A size's price, as a cell's name: "Small price". */
export const sizePriceLabel = (code: string | undefined) => wordOf("services.sizePrices", code)

/** A duration: "45 min", "2h", "1h 30min". */
export function formatMinutes(minutes: number | undefined): string {
  const value = minutes ?? 0
  if (value < 60) return t("services.minutes", { minutes: String(value) })
  const hours = String(Math.floor(value / 60))
  const rest = value % 60
  return rest ? t("services.hoursMinutes", { hours, minutes: String(rest) }) : t("services.hours", { hours })
}

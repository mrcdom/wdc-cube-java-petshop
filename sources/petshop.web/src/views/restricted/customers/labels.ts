// The words of the customers' codes: each code (as the actions write it) becomes the catalog's segment by the pet
// shop's rule (snake_case joined in camelCase, capitals lowered: IN_PROGRESS → inProgress, ON_ACCOUNT → onAccount).
import { t, type MessageKey } from "@root/i18n"

/** A domain code as a segment of a catalog key. */
export function segmentOf(code: string): string {
  return code.toLowerCase().replace(/_([a-z0-9])/g, (_, letter: string) => letter.toUpperCase())
}

/** The text of `prefix.<segment of code>`, or the code itself when the catalog has none. */
function wordOf(prefix: string, code: string | undefined): string {
  if (!code) return ""
  const key = `${prefix}.${segmentOf(code)}` as MessageKey
  const text = t(key)
  return text === key ? code : text
}

/** A customer's situation: ACTIVE, INACTIVE or DEBTOR. */
export const situationLabel = (code: string | undefined) => wordOf("customers.situations", code)

/** A visit's status: SCHEDULED, CONFIRMED, IN_PROGRESS, READY, PICKED_UP or CANCELLED. */
export const visitStatusLabel = (code: string | undefined) => wordOf("customers.history.visitStatus", code)

/** A sale's status: DRAFT, PAID or CANCELLED. */
export const saleStatusLabel = (code: string | undefined) => wordOf("customers.history.saleStatus", code)

/** A payment method: CASH, PIX, DEBIT, CREDIT or ON_ACCOUNT. */
export const methodLabel = (code: string | undefined) => wordOf("customers.history.methods", code)

/** A pet's sex: M or F. */
export const sexLabel = (code: string | undefined) => wordOf("pets.sexes", code)

/** A pet's size: S, M, L or XL. */
export const sizeLabel = (code: string | undefined) => wordOf("pets.sizes", code)

/** The tone of each situation's badge. */
export const SITUATION_TONES: Record<string, "ok" | "neutral" | "danger"> = {
  ACTIVE: "ok",
  INACTIVE: "neutral",
  DEBTOR: "danger",
}

/** The initials of a name: the first letters of its first and last words. */
export function initials(name: string | undefined): string {
  const parts = (name ?? "").split(/\s+/).filter(Boolean)
  return parts
    .filter((_, index) => index === 0 || index === parts.length - 1)
    .map((part) => part[0])
    .join("")
    .toUpperCase()
}

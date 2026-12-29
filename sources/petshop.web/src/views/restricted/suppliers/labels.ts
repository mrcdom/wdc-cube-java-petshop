// The words of the suppliers' codes: a purchase order's status, and its tone.
import { wordOf } from "@root/i18n"
import type { Tone } from "@root/components/ui"

/** A purchase order's status: DRAFT, SENT or RECEIVED. */
export function orderStatusLabel(code: string | undefined): string {
  return wordOf("suppliers.orderStatus", code)
}

/** The tone of each status's badge. */
export const ORDER_TONES: Record<string, Tone> = { DRAFT: "neutral", SENT: "warn", RECEIVED: "ok" }

/** A purchase order's number: "PC-00042". */
export const orderNumber = (id: number | undefined) => `PC-${String(id ?? 0).padStart(5, "0")}`

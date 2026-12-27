// The words of the sales' codes, by the pet shop's rule for a code's segment (ON_ACCOUNT → onAccount).
import { t, type MessageKey } from "@root/i18n"
import type { Tone } from "@root/components/ui"
import { formatMoney } from "@root/format"
import { segmentOf } from "../customers/labels"

function wordOf(prefix: string, code: string | undefined): string {
  if (!code) return ""
  const key = `${prefix}.${segmentOf(code)}` as MessageKey
  const text = t(key)
  return text === key ? code : text
}

/** A payment method: CASH, PIX, DEBIT, CREDIT or ON_ACCOUNT. */
export const methodLabel = (code: string | undefined) => wordOf("sales.method", code)

/** A sale's status: DRAFT, PAID or CANCELLED. */
export const statusLabel = (code: string | undefined) => wordOf("sales.status", code)

/** An item's kind: PRODUCT or SERVICE. */
export const kindLabel = (code: string | undefined) => wordOf("sales.kind", code)

/** The tone of each status's badge. */
export const STATUS_TONES: Record<string, Tone> = { PAID: "ok", CANCELLED: "danger", DRAFT: "warn" }

/** A sale's methods: "Pix + Cash", "Credit 3x". */
export function methodsLabel(methods: readonly string[] | undefined, installments = 1): string {
  const text = (methods ?? []).map(methodLabel).join(" + ")
  return installments > 1 ? `${text} ${installments}x` : text
}

/** A payment: "Credit 3x of R$ 40.00 · R$ 120.00", or "Pix · R$ 120.00". */
export function paymentLabel(method: string | undefined, amount: number | undefined, installments: number | undefined) {
  const name = methodLabel(method)
  const total = formatMoney(amount)
  const count = installments ?? 1
  if (count <= 1) return t("sales.payment", { method: name, total })
  return t("sales.paymentInstallments", {
    method: name,
    count: String(count),
    amount: formatMoney(Math.round((amount ?? 0) / count)),
    total,
  })
}

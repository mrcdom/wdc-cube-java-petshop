// The words of the stock's codes, by the pet shop's rule for a code's segment (OUT_OF_STOCK → outOfStock), and its
// quantities.
import { t, type MessageKey } from "@root/i18n"
import { formatNumber } from "@root/format"
import Sel from "./stock-sel"
import { segmentOf } from "../customers/labels"

function wordOf(prefix: string, code: string | undefined): string {
  if (!code) return ""
  const key = `${prefix}.${segmentOf(code)}` as MessageKey
  const text = t(key)
  return text === key ? code : text
}

/** A level's status: OK, LOW or OUT_OF_STOCK. */
export const statusLabel = (code: string | undefined) => wordOf("products.stockStatus", code)

/** A movement's kind: IN, OUT or ADJUSTMENT. */
export const kindLabel = (code: string | undefined) => wordOf("stock.movement.kinds", code)

/** A grouping: category or supplier. */
export const groupingLabel = (code: string | undefined) => wordOf("stock.groupings", code)

const STATUSES: Record<string, string> = {
  OK: Sel.statusOk,
  LOW: Sel.statusLow,
  OUT_OF_STOCK: Sel.statusOutOfStock,
}

/** The class that colors a status: ok, low, out of stock. */
export const statusClass = (code: string | undefined) => STATUSES[code ?? "OK"]

/** A quantity, the language's way. */
export const quantity = (value: number | undefined) => formatNumber(value ?? 0)

/** A difference with its sign: "+3", "-2", "0". */
export const signed = (value: number) => (value > 0 ? `+${quantity(value)}` : quantity(value))

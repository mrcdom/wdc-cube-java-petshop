// The words of the catalog's codes, by the pet shop's rule for a code's segment (OUT_OF_STOCK → outOfStock,
// super-premium → superPremium), and its price ranges.
import { t, type MessageKey } from "@root/i18n"
import { formatMoney } from "@root/format"
import { segmentOf } from "../customers/labels"

function wordOf(prefix: string, code: string | undefined): string {
  if (!code) return ""
  const key = `${prefix}.${segmentOf(code.replace(/-/g, "_"))}` as MessageKey
  const text = t(key)
  return text === key ? code : text
}

/** A tag: its name, or its code when the catalog of texts has none (a tag a manager made). */
export const tagLabel = (code: string | undefined) => wordOf("products.tags", code)

/** A stock filter: OK, LOW, OUT_OF_STOCK or ALERT. */
export const stockFilterLabel = (code: string | undefined) => wordOf("products.stockFilters", code)

/** A level's status: OK, LOW or OUT_OF_STOCK. */
export const stockStatusLabel = (code: string | undefined) => wordOf("products.stockStatus", code)

/** A price range in cents: "Up to R$19.99", "R$20.00 to R$49.99". */
export function priceRangeLabel(min: number | undefined, max: number | undefined): string {
  if (!min) return t("products.list.priceUpTo", { max: formatMoney(max) })
  return t("format.range", { min: formatMoney(min), max: formatMoney(max) })
}

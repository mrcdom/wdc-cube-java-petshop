/** The CSS selectors of the sales module: its views take their classes from here, never from the scss. */
import GlobalSel from "@root/global-sel"

import "./sales.scss"

const SalesSel = {
  ...GlobalSel,

  foot: "ps-sales__foot",
  items: "ps-sales__items",
  receiptFrame: "ps-sales__receipt-frame",
  statusCancelled: "ps-sales__status--cancelled",
  statusDraft: "ps-sales__status--draft",
  statusPaid: "ps-sales__status--paid",
  summary: "ps-sales__summary",
  total: "ps-sales__total",
} as const

export default SalesSel

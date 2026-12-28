/** The CSS selectors of the stock module: its views take their classes from here, never from the scss. */
import GlobalSel from "@root/global-sel"

import "./stock.scss"

const StockSel = {
  ...GlobalSel,

  countGrid: "ps-stock__count-grid",
  countHead: "ps-stock__count-head",
  countInput: "ps-stock__count-input",
  group: "ps-stock__group",
  kpiDanger: "ps-stock__kpi--danger",
  kpiWarn: "ps-stock__kpi--warn",
  stockKpis: "ps-stock__kpis",
  productImg: "ps-stock__product-img",
  productText: "ps-stock__product-text",
  recent: "ps-stock__recent",
  search: "ps-stock__search",
  statusLow: "ps-stock__status--low",
  statusOk: "ps-stock__status--ok",
  statusOutOfStock: "ps-stock__status--out-of-stock",
  totals: "ps-stock__totals",
} as const

export default StockSel

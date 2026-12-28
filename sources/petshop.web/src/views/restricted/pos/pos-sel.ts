/** The CSS selectors of the pos module: its views take their classes from here, never from the scss. */
import GlobalSel from "@root/global-sel"

import "./pos.scss"

const PosSel = {
  ...GlobalSel,

  auth: "ps-pos__auth",
  cartGrid: "ps-pos__cart-grid",
  cellInput: "ps-pos__cell-input",
  discount: "ps-pos__discount",
  hit: "ps-pos__hit",
  hitOff: "ps-pos__hit--off",
  hitOut: "ps-pos__hit--out",
  hitPrice: "ps-pos__hit-price",
  hitStock: "ps-pos__hit-stock",
  hitText: "ps-pos__hit-text",
  layout: "ps-pos__layout",
  methods: "ps-pos__methods",
  payTotal: "ps-pos__pay-total",
  progress: "ps-pos__progress",
  results: "ps-pos__results",
  resultsNone: "ps-pos__results-none",
  search: "ps-pos__search",
  searchRow: "ps-pos__search-row",
  shortcut: "ps-pos__shortcut",
  shortcutName: "ps-pos__shortcut-name",
  shortcutPrice: "ps-pos__shortcut-price",
  shortcuts: "ps-pos__shortcuts",
  total: "ps-pos__total",
  totals: "ps-pos__totals",
} as const

export default PosSel

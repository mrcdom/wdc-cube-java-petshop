/** The CSS selectors of the cash module: its views take their classes from here, never from the scss. */
import GlobalSel from "@root/global-sel"

import "./cash.scss"

const CashSel = {
  ...GlobalSel,

  cash: "ps-cash",
  amountMinus: "ps-cash__amount--minus",
  amountPlus: "ps-cash__amount--plus",
  boards: "ps-cash__boards",
  closingCoin: "ps-cash__closing-coin",
  closingCoinLabel: "ps-cash__closing-coin-label",
  closingCount: "ps-cash__closing-count",
  closingDiff: "ps-cash__closing-diff",
  closingDiffBad: "ps-cash__closing-diff--bad",
  closingDiffOk: "ps-cash__closing-diff--ok",
  closingIsCoin: "ps-cash__closing-is-coin",
  closingMethods: "ps-cash__closing-methods",
  closingSub: "ps-cash__closing-sub",
  cashGrid: "ps-cash__grid",
  history: "ps-cash__history",
  hstep: "ps-cash__hstep",
  hstepCurrent: "ps-cash__hstep--current",
  hstepDone: "ps-cash__hstep--done",
  hstepMark: "ps-cash__hstep-mark",
  hsteps: "ps-cash__hsteps",
  layout: "ps-cash__layout",
  layoutLoading: "ps-cash__layout--loading",
  open: "ps-cash__open",
  valueList: "ps-cash__value-list",
  valueStrong: "ps-cash__value-strong",
  vstep: "ps-cash__vstep",
  vstepCurrent: "ps-cash__vstep--current",
  vstepDone: "ps-cash__vstep--done",
  vstepMark: "ps-cash__vstep-mark",
  vstepText: "ps-cash__vstep-text",
  vsteps: "ps-cash__vsteps",
  warn: "ps-cash__warn",
} as const

export default CashSel

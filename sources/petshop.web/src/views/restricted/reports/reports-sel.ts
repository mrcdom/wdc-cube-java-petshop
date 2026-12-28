/** The CSS selectors of the reports module: its views take their classes from here, never from the scss. */
import GlobalSel from "@root/global-sel"

import "./reports.scss"

const ReportsSel = {
  ...GlobalSel,

  reports: "ps-reports",
  body: "ps-reports__body",
  reportsGraph: "ps-reports__graph",
  hint: "ps-reports__hint",
  icicle: "ps-reports__icicle",
  icicleBox: "ps-reports__icicle-box",
  icicleText: "ps-reports__icicle-text",
  num: "ps-reports__num",
  pair: "ps-reports__pair",
  period: "ps-reports__period",
  reloading: "ps-reports__reloading",
  table: "ps-reports__table",
  tileLegend: "ps-reports__tile-legend",
  top: "ps-reports__top",
  treePad: "ps-reports__tree-pad",
  treeTable: "ps-reports__tree-table",
} as const

export default ReportsSel

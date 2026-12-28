/** The CSS selectors of the customers module: its views take their classes from here, never from the scss. */
import GlobalSel from "@root/global-sel"

import "./customers.scss"

const CustomersSel = {
  ...GlobalSel,

  avatar: "ps-customers__avatar",
  form: "ps-customers__form",
  head: "ps-customers__head",
  headText: "ps-customers__head-text",
  historyGrid: "ps-customers__history-grid",
  situationActive: "ps-customers__situation--active",
  situationDebtor: "ps-customers__situation--debtor",
  situationInactive: "ps-customers__situation--inactive",
} as const

export default CustomersSel

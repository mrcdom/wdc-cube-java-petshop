/** The CSS selectors of the account module: its views take their classes from here, never from the scss. */
import GlobalSel from "@root/global-sel"

import "./account.scss"

const AccountSel = {
  ...GlobalSel,

  door: "ps-account__door",
  doorBrand: "ps-account__door-brand",
  doorCard: "ps-account__door-card",
  doorError: "ps-account__door-error",
  doorHint: "ps-account__door-hint",
  doorMark: "ps-account__door-mark",
  doorMessage: "ps-account__door-message",
  doorName: "ps-account__door-name",
  doorSubtitle: "ps-account__door-subtitle",
} as const

export default AccountSel

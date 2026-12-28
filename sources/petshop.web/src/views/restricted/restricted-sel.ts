/** The CSS selectors of the restricted module: its views take their classes from here, never from the scss. */
import GlobalSel from "@root/global-sel"

import "./restricted.scss"

const RestrictedSel = {
  ...GlobalSel,

  avatar: "ps-restricted__avatar",
  navItem: "ps-restricted__nav-item",
  navItemCurrent: "ps-restricted__nav-item--current",
  navLabel: "ps-restricted__nav-label",
  shell: "ps-restricted__shell",
  shellCollapsed: "ps-restricted__shell--collapsed",
  shellBody: "ps-restricted__shell-body",
  sidebar: "ps-restricted__sidebar",
  topbar: "ps-restricted__topbar",
  topbarBrand: "ps-restricted__topbar-brand",
  topbarMenu: "ps-restricted__topbar-menu",
  topbarUnit: "ps-restricted__topbar-unit",
  topbarUser: "ps-restricted__topbar-user",
  topbarUserLabel: "ps-restricted__topbar-user-label",
} as const

export default RestrictedSel

/** The CSS selectors of the settings module: its views take their classes from here, never from the scss. */
import GlobalSel from "@root/global-sel"

import "./settings.scss"

const SettingsSel = {
  ...GlobalSel,

  confirmBox: "ps-settings__confirm-box",
  head: "ps-settings__head",
  holidayChips: "ps-settings__holiday-chips",
  hours: "ps-settings__hours",
  hoursLayout: "ps-settings__hours-layout",
  layout: "ps-settings__layout",
  nav: "ps-settings__nav",
  navOn: "ps-settings__nav--on",
  navItem: "ps-settings__nav-item",
  section: "ps-settings__section",
  userUnits: "ps-settings__user-units",
} as const

export default SettingsSel

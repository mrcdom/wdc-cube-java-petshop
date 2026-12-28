/** The CSS selectors of the component module: its views take their classes from here, never from the scss. */
import GlobalSel from "@root/global-sel"

import "./component.scss"

const ComponentSel = {
  ...GlobalSel,

  addressCity: "ps-component__address-city",
} as const

export default ComponentSel

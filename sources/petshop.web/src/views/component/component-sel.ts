/** The CSS selectors of the component module: its views take their classes from here, never from the scss. */
import { moduleSel } from "@root/global-sel"

import "./component.scss"

const ComponentSel = moduleSel({
  addressCity: "ps-component__address-city",
})

export default ComponentSel

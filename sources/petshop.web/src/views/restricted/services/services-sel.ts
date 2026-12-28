/** The CSS selectors of the services module: its views take their classes from here, never from the scss. */
import { moduleSel } from "@root/global-sel"

import "./services.scss"

const ServicesSel = moduleSel({
  adjust: "ps-services__adjust",
  name: "ps-services__name",
  swatch: "ps-services__swatch",
  servicesToolbar: "ps-services__toolbar",
})

export default ServicesSel

/** The CSS selectors of the breeds module: its views take their classes from here, never from the scss. */
import { moduleSel } from "@root/global-sel"

import "./breeds.scss"

const BreedsSel = moduleSel({
  crumb: "ps-breeds__crumb",
  crumbOn: "ps-breeds__crumb--on",
  crumbs: "ps-breeds__crumbs",
  facts: "ps-breeds__facts",
  focus: "ps-breeds__focus",
  hint: "ps-breeds__hint",
  layout: "ps-breeds__layout",
  breedsTree: "ps-breeds__tree",
})

export default BreedsSel

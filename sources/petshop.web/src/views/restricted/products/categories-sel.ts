/** The CSS selectors of the categories module: its views take their classes from here, never from the scss. */
import { moduleSel } from "@root/global-sel"

import "./categories.scss"

const CategoriesSel = moduleSel({
  categories: "ps-categories",
  actions: "ps-categories__actions",
  catList: "ps-categories__cat-list",
  focus: "ps-categories__focus",
  categoriesGraph: "ps-categories__graph",
  hint: "ps-categories__hint",
  layout: "ps-categories__layout",
  relations: "ps-categories__relations",
  categoriesTree: "ps-categories__tree",
})

export default CategoriesSel

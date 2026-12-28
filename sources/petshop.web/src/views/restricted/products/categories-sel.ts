/** The CSS selectors of the categories module: its views take their classes from here, never from the scss. */
import GlobalSel from "@root/global-sel"

import "./categories.scss"

const CategoriesSel = {
  ...GlobalSel,

  categories: "ps-categories",
  actions: "ps-categories__actions",
  catList: "ps-categories__cat-list",
  focus: "ps-categories__focus",
  categoriesGraph: "ps-categories__graph",
  hint: "ps-categories__hint",
  layout: "ps-categories__layout",
  relations: "ps-categories__relations",
  categoriesTree: "ps-categories__tree",
} as const

export default CategoriesSel

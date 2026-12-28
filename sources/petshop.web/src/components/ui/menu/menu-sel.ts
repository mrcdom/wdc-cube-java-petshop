/** The CSS selectors of the UI kit's menu: spread into the global ones. */
import "./menu-button.scss"
import "./edit-cell.scss"

const MenuSel = {
  editCell: "ps-edit-cell",
  editCellInput: "ps-edit-cell__input",
  editCellChanged: "ps-edit-cell--changed",
  menu: "ps-menu",
  menuItem: "ps-menu__item",
  menuItemDanger: "ps-menu__item--danger",
} as const

export default MenuSel

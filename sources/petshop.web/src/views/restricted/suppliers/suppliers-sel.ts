/** The CSS selectors of the suppliers module: its views take their classes from here, never from the scss. */
import GlobalSel from "@root/global-sel"

import "./suppliers.scss"

const SuppliersSel = {
  ...GlobalSel,

  columns: "ps-suppliers__columns",
  contacts: "ps-suppliers__contacts",
  contactsHead: "ps-suppliers__contacts-head",
  contactsRow: "ps-suppliers__contacts-row",
  orderAdd: "ps-suppliers__order-add",
  orderAddPicker: "ps-suppliers__order-add-picker",
  orderAddQty: "ps-suppliers__order-add-qty",
  orderGrid: "ps-suppliers__order-grid",
  orderTotal: "ps-suppliers__order-total",
  ordersGrid: "ps-suppliers__orders-grid",
  qtyInput: "ps-suppliers__qty-input",
} as const

export default SuppliersSel

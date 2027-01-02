// The views of the suppliers: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { SupplierListId } from "@root/generated/contract/presenter/restricted/suppliers/list/SupplierListScope.id"
import { SupplierDetailId } from "@root/generated/contract/presenter/restricted/suppliers/detail/SupplierDetailScope.id"
import { SupplierOrderId } from "@root/generated/contract/presenter/restricted/suppliers/detail/order/SupplierOrderScope.id"

const view = onDemand(() => import("./views"))

export const SUPPLIERS: Registration[] = [
  { id: SupplierListId, view: view("SupplierListView") },
  { id: SupplierDetailId, view: view("SupplierDetailView") },
  { id: SupplierOrderId, view: view("SupplierOrderView") },
]

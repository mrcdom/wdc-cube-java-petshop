// The views of the suppliers: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { SupplierListEmitter } from "@root/generated/contract/presenter/restricted/suppliers/list/SupplierListScope"
import { SupplierDetailEmitter } from "@root/generated/contract/presenter/restricted/suppliers/detail/SupplierDetailScope"
import { SupplierOrderEmitter } from "@root/generated/contract/presenter/restricted/suppliers/detail/order/SupplierOrderScope"

const view = onDemand(() => import("./views"))

export const SUPPLIERS: Registration[] = [
  { emitter: SupplierListEmitter, view: view("SupplierListView") },
  { emitter: SupplierDetailEmitter, view: view("SupplierDetailView") },
  { emitter: SupplierOrderEmitter, view: view("SupplierOrderView") },
]

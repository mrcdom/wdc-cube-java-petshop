// The views of the sales: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { SalesEmitter } from "@root/generated/contract/presenter/restricted/sales/SalesScope"
import { SaleDetailEmitter } from "@root/generated/contract/presenter/restricted/sales/detail/SaleDetailScope"

const view = onDemand(() => import("./views"))

export const SALES: Registration[] = [
  { emitter: SalesEmitter, view: view("SalesView") },
  { emitter: SaleDetailEmitter, view: view("SaleDetailView") },
]

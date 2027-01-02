// The views of the sales: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { SalesId } from "@root/generated/contract/presenter/restricted/sales/SalesScope.id"
import { SaleDetailId } from "@root/generated/contract/presenter/restricted/sales/detail/SaleDetailScope.id"

const view = onDemand(() => import("./views"))

export const SALES: Registration[] = [
  { id: SalesId, view: view("SalesView") },
  { id: SaleDetailId, view: view("SaleDetailView") },
]

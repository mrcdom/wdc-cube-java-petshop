// The views of the stock: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { StockId } from "@root/generated/contract/presenter/restricted/stock/StockScope.id"
import { StockMovementId } from "@root/generated/contract/presenter/restricted/stock/movement/StockMovementScope.id"
import { StockCountId } from "@root/generated/contract/presenter/restricted/stock/count/StockCountScope.id"

const view = onDemand(() => import("./views"))

export const STOCK: Registration[] = [
  { id: StockId, view: view("StockView") },
  { id: StockMovementId, view: view("StockMovementView") },
  { id: StockCountId, view: view("StockCountView") },
]

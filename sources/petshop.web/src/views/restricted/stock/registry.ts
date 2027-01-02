// The views of the stock: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { StockEmitter } from "@root/generated/contract/presenter/restricted/stock/StockScope"
import { StockMovementEmitter } from "@root/generated/contract/presenter/restricted/stock/movement/StockMovementScope"
import { StockCountEmitter } from "@root/generated/contract/presenter/restricted/stock/count/StockCountScope"

const view = onDemand(() => import("./views"))

export const STOCK: Registration[] = [
  { emitter: StockEmitter, view: view("StockView") },
  { emitter: StockMovementEmitter, view: view("StockMovementView") },
  { emitter: StockCountEmitter, view: view("StockCountView") },
]

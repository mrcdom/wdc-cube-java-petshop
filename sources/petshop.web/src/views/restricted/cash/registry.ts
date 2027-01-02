// The views of the cash register: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { CashEmitter } from "@root/generated/contract/presenter/restricted/cash/CashScope"
import { CashWithdrawalEmitter } from "@root/generated/contract/presenter/restricted/cash/withdrawal/CashWithdrawalScope"
import { CashClosingEmitter } from "@root/generated/contract/presenter/restricted/cash/closing/CashClosingScope"

const view = onDemand(() => import("./views"))

export const CASH: Registration[] = [
  { emitter: CashEmitter, view: view("CashView") },
  { emitter: CashWithdrawalEmitter, view: view("CashWithdrawalView") },
  { emitter: CashClosingEmitter, view: view("CashClosingView") },
]

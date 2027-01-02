// The views of the cash register: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { CashId } from "@root/generated/contract/presenter/restricted/cash/CashScope.id"
import { CashWithdrawalId } from "@root/generated/contract/presenter/restricted/cash/withdrawal/CashWithdrawalScope.id"
import { CashClosingId } from "@root/generated/contract/presenter/restricted/cash/closing/CashClosingScope.id"

const view = onDemand(() => import("./views"))

export const CASH: Registration[] = [
  { id: CashId, view: view("CashView") },
  { id: CashWithdrawalId, view: view("CashWithdrawalView") },
  { id: CashClosingId, view: view("CashClosingView") },
]

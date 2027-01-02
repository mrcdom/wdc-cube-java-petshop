// The views of the point of sale: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { PosId } from "@root/generated/contract/presenter/restricted/pos/PosScope.id"
import { PosPaymentId } from "@root/generated/contract/presenter/restricted/pos/payment/PosPaymentScope.id"
import { PosReceiptId } from "@root/generated/contract/presenter/restricted/pos/receipt/PosReceiptScope.id"

const view = onDemand(() => import("./views"))

export const POS: Registration[] = [
  { id: PosId, view: view("PosView") },
  { id: PosPaymentId, view: view("PosPaymentView") },
  { id: PosReceiptId, view: view("PosReceiptView") },
]

// The views of the point of sale: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { PosEmitter } from "@root/generated/contract/presenter/restricted/pos/PosScope"
import { PosPaymentEmitter } from "@root/generated/contract/presenter/restricted/pos/payment/PosPaymentScope"
import { PosReceiptEmitter } from "@root/generated/contract/presenter/restricted/pos/receipt/PosReceiptScope"

const view = onDemand(() => import("./views"))

export const POS: Registration[] = [
  { emitter: PosEmitter, view: view("PosView") },
  { emitter: PosPaymentEmitter, view: view("PosPaymentView") },
  { emitter: PosReceiptEmitter, view: view("PosReceiptView") },
]

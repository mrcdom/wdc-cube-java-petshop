// The views of the services: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { ServicesEmitter } from "@root/generated/contract/presenter/restricted/services/ServicesScope"
import { ServiceNewEmitter } from "@root/generated/contract/presenter/restricted/services/newservice/ServiceNewScope"

const view = onDemand(() => import("./views"))

export const SERVICES: Registration[] = [
  { emitter: ServicesEmitter, view: view("ServicesView") },
  { emitter: ServiceNewEmitter, view: view("ServiceNewView") },
]

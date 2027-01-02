// The views of the services: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { ServicesId } from "@root/generated/contract/presenter/restricted/services/ServicesScope.id"
import { ServiceNewId } from "@root/generated/contract/presenter/restricted/services/newservice/ServiceNewScope.id"

const view = onDemand(() => import("./views"))

export const SERVICES: Registration[] = [
  { id: ServicesId, view: view("ServicesView") },
  { id: ServiceNewId, view: view("ServiceNewView") },
]

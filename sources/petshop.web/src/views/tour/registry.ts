// The views of the tour: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../on-demand"
import { TourEmitter } from "@root/generated/contract/presenter/restricted/tour/TourScope"

const view = onDemand(() => import("./views"))

export const TOUR: Registration[] = [
  { emitter: TourEmitter, view: view("TourView") },
]

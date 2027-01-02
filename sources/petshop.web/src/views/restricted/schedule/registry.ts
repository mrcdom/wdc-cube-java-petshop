// The views of the schedule: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { ScheduleEmitter } from "@root/generated/contract/presenter/restricted/schedule/ScheduleScope"
import { ScheduleNewEmitter } from "@root/generated/contract/presenter/restricted/schedule/newvisit/ScheduleNewScope"
import { ScheduleVisitEmitter } from "@root/generated/contract/presenter/restricted/schedule/visit/ScheduleVisitScope"

const view = onDemand(() => import("./views"))

export const SCHEDULE: Registration[] = [
  { emitter: ScheduleEmitter, view: view("ScheduleView") },
  { emitter: ScheduleNewEmitter, view: view("ScheduleNewView") },
  { emitter: ScheduleVisitEmitter, view: view("ScheduleVisitView") },
]

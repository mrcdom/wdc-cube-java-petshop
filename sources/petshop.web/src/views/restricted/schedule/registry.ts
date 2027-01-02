// The views of the schedule: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { ScheduleId } from "@root/generated/contract/presenter/restricted/schedule/ScheduleScope.id"
import { ScheduleNewId } from "@root/generated/contract/presenter/restricted/schedule/newvisit/ScheduleNewScope.id"
import { ScheduleVisitId } from "@root/generated/contract/presenter/restricted/schedule/visit/ScheduleVisitScope.id"

const view = onDemand(() => import("./views"))

export const SCHEDULE: Registration[] = [
  { id: ScheduleId, view: view("ScheduleView") },
  { id: ScheduleNewId, view: view("ScheduleNewView") },
  { id: ScheduleVisitId, view: view("ScheduleVisitView") },
]

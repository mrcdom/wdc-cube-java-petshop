// The views of the dashboard: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { DashboardEmitter } from "@root/generated/contract/presenter/restricted/dashboard/DashboardScope"
import { ScheduleCardEmitter } from "@root/generated/contract/presenter/restricted/dashboard/ScheduleCardScope"
import { SalesCardEmitter } from "@root/generated/contract/presenter/restricted/dashboard/SalesCardScope"
import { GoalCardEmitter } from "@root/generated/contract/presenter/restricted/dashboard/GoalCardScope"
import { CampaignsCardEmitter } from "@root/generated/contract/presenter/restricted/dashboard/CampaignsCardScope"
import { ProductsCardEmitter } from "@root/generated/contract/presenter/restricted/dashboard/ProductsCardScope"
import { AlertsCardEmitter } from "@root/generated/contract/presenter/restricted/dashboard/AlertsCardScope"

const view = onDemand(() => import("./views"))

export const DASHBOARD: Registration[] = [
  { emitter: DashboardEmitter, view: view("DashboardView") },
  { emitter: ScheduleCardEmitter, view: view("ScheduleCardView") },
  { emitter: SalesCardEmitter, view: view("SalesCardView") },
  { emitter: GoalCardEmitter, view: view("GoalCardView") },
  { emitter: CampaignsCardEmitter, view: view("CampaignsCardView") },
  { emitter: ProductsCardEmitter, view: view("ProductsCardView") },
  { emitter: AlertsCardEmitter, view: view("AlertsCardView") },
]

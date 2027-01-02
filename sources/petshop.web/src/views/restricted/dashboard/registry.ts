// The views of the dashboard: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { DashboardId } from "@root/generated/contract/presenter/restricted/dashboard/DashboardScope.id"
import { ScheduleCardId } from "@root/generated/contract/presenter/restricted/dashboard/ScheduleCardScope.id"
import { SalesCardId } from "@root/generated/contract/presenter/restricted/dashboard/SalesCardScope.id"
import { GoalCardId } from "@root/generated/contract/presenter/restricted/dashboard/GoalCardScope.id"
import { CampaignsCardId } from "@root/generated/contract/presenter/restricted/dashboard/CampaignsCardScope.id"
import { ProductsCardId } from "@root/generated/contract/presenter/restricted/dashboard/ProductsCardScope.id"
import { AlertsCardId } from "@root/generated/contract/presenter/restricted/dashboard/AlertsCardScope.id"

const view = onDemand(() => import("./views"))

export const DASHBOARD: Registration[] = [
  { id: DashboardId, view: view("DashboardView") },
  { id: ScheduleCardId, view: view("ScheduleCardView") },
  { id: SalesCardId, view: view("SalesCardView") },
  { id: GoalCardId, view: view("GoalCardView") },
  { id: CampaignsCardId, view: view("CampaignsCardView") },
  { id: ProductsCardId, view: view("ProductsCardView") },
  { id: AlertsCardId, view: view("AlertsCardView") },
]

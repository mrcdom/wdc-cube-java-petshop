// The views of the reports: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { ReportsId } from "@root/generated/contract/presenter/restricted/reports/ReportsScope.id"
import { SalesReportId } from "@root/generated/contract/presenter/restricted/reports/SalesReportScope.id"
import { UnitsReportId } from "@root/generated/contract/presenter/restricted/reports/UnitsReportScope.id"
import { TreeReportId } from "@root/generated/contract/presenter/restricted/reports/TreeReportScope.id"
import { ServicesReportId } from "@root/generated/contract/presenter/restricted/reports/ServicesReportScope.id"
import { ReferralsReportId } from "@root/generated/contract/presenter/restricted/reports/ReferralsReportScope.id"
import { BasketReportId } from "@root/generated/contract/presenter/restricted/reports/BasketReportScope.id"

const view = onDemand(() => import("./views"))

export const REPORTS: Registration[] = [
  { id: ReportsId, view: view("ReportsView") },
  { id: SalesReportId, view: view("SalesReportView") },
  { id: UnitsReportId, view: view("UnitsReportView") },
  { id: TreeReportId, view: view("TreeReportView") },
  { id: ServicesReportId, view: view("ServicesReportView") },
  { id: ReferralsReportId, view: view("ReferralsReportView") },
  { id: BasketReportId, view: view("BasketReportView") },
]

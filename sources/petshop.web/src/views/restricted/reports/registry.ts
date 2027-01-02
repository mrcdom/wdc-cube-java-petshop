// The views of the reports: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { ReportsEmitter } from "@root/generated/contract/presenter/restricted/reports/ReportsScope"
import { SalesReportEmitter } from "@root/generated/contract/presenter/restricted/reports/SalesReportScope"
import { UnitsReportEmitter } from "@root/generated/contract/presenter/restricted/reports/UnitsReportScope"
import { TreeReportEmitter } from "@root/generated/contract/presenter/restricted/reports/TreeReportScope"
import { ServicesReportEmitter } from "@root/generated/contract/presenter/restricted/reports/ServicesReportScope"
import { ReferralsReportEmitter } from "@root/generated/contract/presenter/restricted/reports/ReferralsReportScope"
import { BasketReportEmitter } from "@root/generated/contract/presenter/restricted/reports/BasketReportScope"

const view = onDemand(() => import("./views"))

export const REPORTS: Registration[] = [
  { emitter: ReportsEmitter, view: view("ReportsView") },
  { emitter: SalesReportEmitter, view: view("SalesReportView") },
  { emitter: UnitsReportEmitter, view: view("UnitsReportView") },
  { emitter: TreeReportEmitter, view: view("TreeReportView") },
  { emitter: ServicesReportEmitter, view: view("ServicesReportView") },
  { emitter: ReferralsReportEmitter, view: view("ReferralsReportView") },
  { emitter: BasketReportEmitter, view: view("BasketReportView") },
]

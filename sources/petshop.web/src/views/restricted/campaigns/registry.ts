// The views of the campaigns: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { CampaignsId } from "@root/generated/contract/presenter/restricted/campaigns/CampaignsScope.id"
import { CampaignEditorId } from "@root/generated/contract/presenter/restricted/campaigns/editor/CampaignEditorScope.id"

const view = onDemand(() => import("./views"))

export const CAMPAIGNS: Registration[] = [
  { id: CampaignsId, view: view("CampaignsView") },
  { id: CampaignEditorId, view: view("CampaignEditorView") },
]

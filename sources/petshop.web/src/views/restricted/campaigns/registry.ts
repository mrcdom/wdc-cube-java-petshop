// The views of the campaigns: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { CampaignsEmitter } from "@root/generated/contract/presenter/restricted/campaigns/CampaignsScope"
import { CampaignEditorEmitter } from "@root/generated/contract/presenter/restricted/campaigns/editor/CampaignEditorScope"

const view = onDemand(() => import("./views"))

export const CAMPAIGNS: Registration[] = [
  { emitter: CampaignsEmitter, view: view("CampaignsView") },
  { emitter: CampaignEditorEmitter, view: view("CampaignEditorView") },
]

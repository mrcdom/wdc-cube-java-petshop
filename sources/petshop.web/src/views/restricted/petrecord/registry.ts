// The views of the pet's record: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { PetRecordId } from "@root/generated/contract/presenter/restricted/petrecord/PetRecordScope.id"
import { PetSummaryTabId } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetSummaryTabScope.id"
import { PetDataTabId } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetDataTabScope.id"
import { PetVaccinesTabId } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetVaccinesTabScope.id"
import { PetNotesTabId } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetNotesTabScope.id"
import { PetWeightTabId } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetWeightTabScope.id"
import { PetPedigreeTabId } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetPedigreeTabScope.id"
import { PetPhotosTabId } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetPhotosTabScope.id"

const view = onDemand(() => import("./views"))

export const PET_RECORD: Registration[] = [
  { id: PetRecordId, view: view("PetRecordView") },
  { id: PetSummaryTabId, view: view("PetSummaryTabView") },
  { id: PetDataTabId, view: view("PetDataTabView") },
  { id: PetVaccinesTabId, view: view("PetVaccinesTabView") },
  { id: PetNotesTabId, view: view("PetNotesTabView") },
  { id: PetWeightTabId, view: view("PetWeightTabView") },
  { id: PetPedigreeTabId, view: view("PetPedigreeTabView") },
  { id: PetPhotosTabId, view: view("PetPhotosTabView") },
]

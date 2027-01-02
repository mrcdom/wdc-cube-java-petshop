// The views of the pet's record: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { PetRecordEmitter } from "@root/generated/contract/presenter/restricted/petrecord/PetRecordScope"
import { PetSummaryTabEmitter } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetSummaryTabScope"
import { PetDataTabEmitter } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetDataTabScope"
import { PetVaccinesTabEmitter } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetVaccinesTabScope"
import { PetNotesTabEmitter } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetNotesTabScope"
import { PetWeightTabEmitter } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetWeightTabScope"
import { PetPedigreeTabEmitter } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetPedigreeTabScope"
import { PetPhotosTabEmitter } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetPhotosTabScope"

const view = onDemand(() => import("./views"))

export const PET_RECORD: Registration[] = [
  { emitter: PetRecordEmitter, view: view("PetRecordView") },
  { emitter: PetSummaryTabEmitter, view: view("PetSummaryTabView") },
  { emitter: PetDataTabEmitter, view: view("PetDataTabView") },
  { emitter: PetVaccinesTabEmitter, view: view("PetVaccinesTabView") },
  { emitter: PetNotesTabEmitter, view: view("PetNotesTabView") },
  { emitter: PetWeightTabEmitter, view: view("PetWeightTabView") },
  { emitter: PetPedigreeTabEmitter, view: view("PetPedigreeTabView") },
  { emitter: PetPhotosTabEmitter, view: view("PetPhotosTabView") },
]

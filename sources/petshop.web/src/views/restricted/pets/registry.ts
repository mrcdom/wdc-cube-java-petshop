// The views of the pets: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { PetListEmitter } from "@root/generated/contract/presenter/restricted/pets/list/PetListScope"

const view = onDemand(() => import("./views"))

export const PETS: Registration[] = [
  { emitter: PetListEmitter, view: view("PetListView") },
]

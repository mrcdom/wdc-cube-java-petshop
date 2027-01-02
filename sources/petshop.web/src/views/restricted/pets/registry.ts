// The views of the pets: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { PetListId } from "@root/generated/contract/presenter/restricted/pets/list/PetListScope.id"

const view = onDemand(() => import("./views"))

export const PETS: Registration[] = [
  { id: PetListId, view: view("PetListView") },
]

// The views of the breeds: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { BreedsEmitter } from "@root/generated/contract/presenter/restricted/breeds/BreedsScope"

const view = onDemand(() => import("./views"))

export const BREEDS: Registration[] = [
  { emitter: BreedsEmitter, view: view("BreedsView") },
]

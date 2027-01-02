// The views of the components several modules host: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../on-demand"
import { PeriodPickerEmitter } from "@root/generated/contract/component/periodpicker/PeriodPickerScope"
import { CustomerPickerEmitter } from "@root/generated/contract/component/customerpicker/CustomerPickerScope"
import { ProductPickerEmitter } from "@root/generated/contract/component/productpicker/ProductPickerScope"
import { AddressFormEmitter } from "@root/generated/contract/component/address/AddressFormScope"

const view = onDemand(() => import("./views"))

export const COMPONENTS: Registration[] = [
  { emitter: PeriodPickerEmitter, view: view("PeriodPickerView") },
  { emitter: CustomerPickerEmitter, view: view("CustomerPickerView") },
  { emitter: ProductPickerEmitter, view: view("ProductPickerView") },
  { emitter: AddressFormEmitter, view: view("AddressFormView") },
]

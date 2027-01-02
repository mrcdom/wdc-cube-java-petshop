// The views of the components several modules host: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../on-demand"
import { PeriodPickerId } from "@root/generated/contract/component/periodpicker/PeriodPickerScope.id"
import { CustomerPickerId } from "@root/generated/contract/component/customerpicker/CustomerPickerScope.id"
import { ProductPickerId } from "@root/generated/contract/component/productpicker/ProductPickerScope.id"
import { AddressFormId } from "@root/generated/contract/component/address/AddressFormScope.id"

const view = onDemand(() => import("./views"))

export const COMPONENTS: Registration[] = [
  { id: PeriodPickerId, view: view("PeriodPickerView") },
  { id: CustomerPickerId, view: view("CustomerPickerView") },
  { id: ProductPickerId, view: view("ProductPickerView") },
  { id: AddressFormId, view: view("AddressFormView") },
]

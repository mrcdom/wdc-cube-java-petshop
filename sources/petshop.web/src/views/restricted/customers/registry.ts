// The views of the customers: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { CustomerListEmitter } from "@root/generated/contract/presenter/restricted/customers/list/CustomerListScope"
import { CustomerNewEmitter } from "@root/generated/contract/presenter/restricted/customers/list/newcustomer/CustomerNewScope"
import { CustomerFormEmitter } from "@root/generated/contract/presenter/restricted/customers/form/CustomerFormScope"
import { CustomerDetailEmitter } from "@root/generated/contract/presenter/restricted/customers/detail/CustomerDetailScope"
import { CustomerPetsTabEmitter } from "@root/generated/contract/presenter/restricted/customers/detail/CustomerPetsTabScope"
import { CustomerHistoryTabEmitter } from "@root/generated/contract/presenter/restricted/customers/detail/CustomerHistoryTabScope"
import { CustomerDeleteEmitter } from "@root/generated/contract/presenter/restricted/customers/detail/delete/CustomerDeleteScope"

const view = onDemand(() => import("./views"))

export const CUSTOMERS: Registration[] = [
  { emitter: CustomerListEmitter, view: view("CustomerListView") },
  { emitter: CustomerNewEmitter, view: view("CustomerNewView") },
  { emitter: CustomerFormEmitter, view: view("CustomerFormView") },
  { emitter: CustomerDetailEmitter, view: view("CustomerDetailView") },
  { emitter: CustomerPetsTabEmitter, view: view("CustomerPetsTabView") },
  { emitter: CustomerHistoryTabEmitter, view: view("CustomerHistoryTabView") },
  { emitter: CustomerDeleteEmitter, view: view("CustomerDeleteView") },
]

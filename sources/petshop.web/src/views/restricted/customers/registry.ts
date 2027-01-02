// The views of the customers: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { CustomerListId } from "@root/generated/contract/presenter/restricted/customers/list/CustomerListScope.id"
import { CustomerNewId } from "@root/generated/contract/presenter/restricted/customers/list/newcustomer/CustomerNewScope.id"
import { CustomerFormId } from "@root/generated/contract/presenter/restricted/customers/form/CustomerFormScope.id"
import { CustomerDetailId } from "@root/generated/contract/presenter/restricted/customers/detail/CustomerDetailScope.id"
import { CustomerPetsTabId } from "@root/generated/contract/presenter/restricted/customers/detail/CustomerPetsTabScope.id"
import { CustomerHistoryTabId } from "@root/generated/contract/presenter/restricted/customers/detail/CustomerHistoryTabScope.id"
import { CustomerDeleteId } from "@root/generated/contract/presenter/restricted/customers/detail/delete/CustomerDeleteScope.id"

const view = onDemand(() => import("./views"))

export const CUSTOMERS: Registration[] = [
  { id: CustomerListId, view: view("CustomerListView") },
  { id: CustomerNewId, view: view("CustomerNewView") },
  { id: CustomerFormId, view: view("CustomerFormView") },
  { id: CustomerDetailId, view: view("CustomerDetailView") },
  { id: CustomerPetsTabId, view: view("CustomerPetsTabView") },
  { id: CustomerHistoryTabId, view: view("CustomerHistoryTabView") },
  { id: CustomerDeleteId, view: view("CustomerDeleteView") },
]

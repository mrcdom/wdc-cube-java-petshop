// Every view of the shell, under the id of the scope it draws: what main.tsx registers, and what a test checks
// against the generated contract (each scope of the presentation has its view). The page's frame comes with the page;
// each module lists its own views, which come the first time one is drawn (ADR 0010).
import type { Component } from "solid-js"
import { BrowserEmitter, type ViewProps } from "@root/bridge"
import { RootId } from "@root/generated/contract/presenter/RootScope.id"
import { RestrictedId, NavItemId } from "@root/generated/contract/presenter/restricted/RestrictedScope.id"
import { SectionId } from "@root/generated/contract/presenter/restricted/SectionScope.id"
import { ConfirmId } from "@root/generated/contract/br/com/wdc/framework/cube/ConfirmScope.id"
import { AlertId } from "@root/generated/contract/br/com/wdc/framework/cube/AlertScope.id"
import type { Registration } from "./on-demand"
import { BrowserView } from "./browser/BrowserView"
import { RootView } from "./root/RootView"
import { RestrictedView, NavItemView } from "./restricted/RestrictedView"
import { SectionView } from "./restricted/SectionView"
import { ConfirmView, AlertView } from "./dialog/DialogViews"
import { ACCOUNT } from "./account/registry"
import { TOUR } from "./tour/registry"
import { COMPONENTS } from "./component/registry"
import { CUSTOMERS } from "./restricted/customers/registry"
import { SUPPLIERS } from "./restricted/suppliers/registry"
import { SALES } from "./restricted/sales/registry"
import { POS } from "./restricted/pos/registry"
import { CASH } from "./restricted/cash/registry"
import { SERVICES } from "./restricted/services/registry"
import { STOCK } from "./restricted/stock/registry"
import { PRODUCTS } from "./restricted/products/registry"
import { SCHEDULE } from "./restricted/schedule/registry"
import { BREEDS } from "./restricted/breeds/registry"
import { CAMPAIGNS } from "./restricted/campaigns/registry"
import { SETTINGS } from "./restricted/settings/registry"
import { DASHBOARD } from "./restricted/dashboard/registry"
import { REPORTS } from "./restricted/reports/registry"
import { PETS } from "./restricted/pets/registry"
import { PET_RECORD } from "./restricted/petrecord/registry"

/** The page's frame: what is on screen whatever the section is. */
const FRAME: Registration[] = [
  { id: BrowserEmitter.CLASS_ID, view: BrowserView },
  { id: RootId, view: RootView },
  { id: RestrictedId, view: RestrictedView },
  { id: NavItemId, view: NavItemView as Component<ViewProps> },
  { id: SectionId, view: SectionView },
  { id: ConfirmId, view: ConfirmView },
  { id: AlertId, view: AlertView },
]

export const VIEWS: Registration[] = [
  ...FRAME,
  ...ACCOUNT,
  ...TOUR,
  ...COMPONENTS,
  ...CUSTOMERS,
  ...SUPPLIERS,
  ...SALES,
  ...POS,
  ...CASH,
  ...SERVICES,
  ...STOCK,
  ...PRODUCTS,
  ...SCHEDULE,
  ...BREEDS,
  ...CAMPAIGNS,
  ...SETTINGS,
  ...DASHBOARD,
  ...REPORTS,
  ...PETS,
  ...PET_RECORD,
]

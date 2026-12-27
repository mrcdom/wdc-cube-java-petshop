// Every view of the shell, under the emitter of the scope it draws: what main.tsx registers, and what a test checks
// against the generated contract (each scope of the presentation has its view).
import type { Component } from "solid-js"
import { BrowserEmitter, type ViewProps } from "@root/bridge"
import { RootEmitter } from "@root/generated/contract/presenter/RootScope"
import { SignInEmitter } from "@root/generated/contract/presenter/account/signin/SignInScope"
import { ForgotPasswordEmitter } from "@root/generated/contract/presenter/account/forgot/ForgotPasswordScope"
import { NavItemEmitter, RestrictedEmitter } from "@root/generated/contract/presenter/restricted/RestrictedScope"
import { SectionEmitter } from "@root/generated/contract/presenter/restricted/SectionScope"
import { TourEmitter } from "@root/generated/contract/presenter/restricted/tour/TourScope"
import { AddressFormEmitter } from "@root/generated/contract/component/address/AddressFormScope"
import { CustomerPickerEmitter } from "@root/generated/contract/component/customerpicker/CustomerPickerScope"
import { PeriodPickerEmitter } from "@root/generated/contract/component/periodpicker/PeriodPickerScope"
import { ProductPickerEmitter } from "@root/generated/contract/component/productpicker/ProductPickerScope"
import { AlertEmitter } from "@root/generated/contract/br/com/wdc/framework/cube/AlertScope"
import { ConfirmEmitter } from "@root/generated/contract/br/com/wdc/framework/cube/ConfirmScope"
import { BrowserView } from "./browser/BrowserView"
import { RootView } from "./root/RootView"
import { AlertView, ConfirmView } from "./dialog/DialogViews"
import { SignInView } from "./account/SignInView"
import { ForgotPasswordView } from "./account/ForgotPasswordView"
import { NavItemView, RestrictedView } from "./restricted/RestrictedView"
import { SectionView } from "./restricted/SectionView"
import { TourView } from "./tour/TourView"
import { AddressFormView } from "./component/AddressFormView"
import { CustomerPickerView } from "./component/CustomerPickerView"
import { PeriodPickerView } from "./component/PeriodPickerView"
import { ProductPickerView } from "./component/ProductPickerView"

export type Registration = { emitter: { readonly CLASS_ID: string }; view: Component<ViewProps> }

export const VIEWS: Registration[] = [
  { emitter: BrowserEmitter as unknown as { CLASS_ID: string }, view: BrowserView },
  { emitter: RootEmitter, view: RootView },
  { emitter: SignInEmitter, view: SignInView },
  { emitter: ForgotPasswordEmitter, view: ForgotPasswordView },
  { emitter: RestrictedEmitter, view: RestrictedView },
  { emitter: NavItemEmitter, view: NavItemView as Component<ViewProps> },
  { emitter: SectionEmitter, view: SectionView },
  { emitter: TourEmitter, view: TourView },
  { emitter: PeriodPickerEmitter, view: PeriodPickerView },
  { emitter: CustomerPickerEmitter, view: CustomerPickerView },
  { emitter: ProductPickerEmitter, view: ProductPickerView },
  { emitter: AddressFormEmitter, view: AddressFormView },
  { emitter: ConfirmEmitter, view: ConfirmView },
  { emitter: AlertEmitter, view: AlertView },
]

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
import { CustomerListEmitter } from "@root/generated/contract/presenter/restricted/customers/list/CustomerListScope"
import { CustomerNewEmitter } from "@root/generated/contract/presenter/restricted/customers/list/newcustomer/CustomerNewScope"
import { CustomerFormEmitter } from "@root/generated/contract/presenter/restricted/customers/form/CustomerFormScope"
import { CustomerDetailEmitter } from "@root/generated/contract/presenter/restricted/customers/detail/CustomerDetailScope"
import { CustomerPetsTabEmitter } from "@root/generated/contract/presenter/restricted/customers/detail/CustomerPetsTabScope"
import { CustomerHistoryTabEmitter } from "@root/generated/contract/presenter/restricted/customers/detail/CustomerHistoryTabScope"
import { CustomerDeleteEmitter } from "@root/generated/contract/presenter/restricted/customers/detail/delete/CustomerDeleteScope"
import { PetListEmitter } from "@root/generated/contract/presenter/restricted/pets/list/PetListScope"
import { PetRecordEmitter } from "@root/generated/contract/presenter/restricted/petrecord/PetRecordScope"
import { PetSummaryTabEmitter } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetSummaryTabScope"
import { PetDataTabEmitter } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetDataTabScope"
import { PetVaccinesTabEmitter } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetVaccinesTabScope"
import { PetNotesTabEmitter } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetNotesTabScope"
import { PetWeightTabEmitter } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetWeightTabScope"
import { PetPedigreeTabEmitter } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetPedigreeTabScope"
import { PetPhotosTabEmitter } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetPhotosTabScope"
import { SupplierListEmitter } from "@root/generated/contract/presenter/restricted/suppliers/list/SupplierListScope"
import { SupplierDetailEmitter } from "@root/generated/contract/presenter/restricted/suppliers/detail/SupplierDetailScope"
import { SupplierOrderEmitter } from "@root/generated/contract/presenter/restricted/suppliers/detail/order/SupplierOrderScope"
import { SalesEmitter } from "@root/generated/contract/presenter/restricted/sales/SalesScope"
import { SaleDetailEmitter } from "@root/generated/contract/presenter/restricted/sales/detail/SaleDetailScope"
import { PosEmitter } from "@root/generated/contract/presenter/restricted/pos/PosScope"
import { PosPaymentEmitter } from "@root/generated/contract/presenter/restricted/pos/payment/PosPaymentScope"
import { PosReceiptEmitter } from "@root/generated/contract/presenter/restricted/pos/receipt/PosReceiptScope"
import { CashEmitter } from "@root/generated/contract/presenter/restricted/cash/CashScope"
import { CashWithdrawalEmitter } from "@root/generated/contract/presenter/restricted/cash/withdrawal/CashWithdrawalScope"
import { CashClosingEmitter } from "@root/generated/contract/presenter/restricted/cash/closing/CashClosingScope"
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
import { PetListView } from "./restricted/pets/PetListView"
import { PetRecordView } from "./restricted/petrecord/PetRecordView"
import { PetSummaryTabView } from "./restricted/petrecord/PetSummaryTabView"
import { PetDataTabView } from "./restricted/petrecord/PetDataTabView"
import { PetVaccinesTabView } from "./restricted/petrecord/PetVaccinesTabView"
import { PetNotesTabView } from "./restricted/petrecord/PetNotesTabView"
import { PetWeightTabView } from "./restricted/petrecord/PetWeightTabView"
import { PetPedigreeTabView } from "./restricted/petrecord/PetPedigreeTabView"
import { PetPhotosTabView } from "./restricted/petrecord/PetPhotosTabView"
import { CustomerListView } from "./restricted/customers/CustomerListView"
import { CustomerNewView } from "./restricted/customers/CustomerNewView"
import { CustomerFormView } from "./restricted/customers/CustomerFormView"
import { CustomerDetailView } from "./restricted/customers/CustomerDetailView"
import { CustomerPetsTabView } from "./restricted/customers/CustomerPetsTabView"
import { CustomerHistoryTabView } from "./restricted/customers/CustomerHistoryTabView"
import { CustomerDeleteView } from "./restricted/customers/CustomerDeleteView"
import { SupplierListView } from "./restricted/suppliers/SupplierListView"
import { SupplierDetailView } from "./restricted/suppliers/SupplierDetailView"
import { SupplierOrderView } from "./restricted/suppliers/SupplierOrderView"
import { SalesView } from "./restricted/sales/SalesView"
import { SaleDetailView } from "./restricted/sales/SaleDetailView"
import { PosView } from "./restricted/pos/PosView"
import { PosPaymentView } from "./restricted/pos/PosPaymentView"
import { PosReceiptView } from "./restricted/pos/PosReceiptView"
import { CashView } from "./restricted/cash/CashView"
import { CashWithdrawalView } from "./restricted/cash/CashWithdrawalView"
import { CashClosingView } from "./restricted/cash/CashClosingView"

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
  { emitter: CustomerListEmitter, view: CustomerListView },
  { emitter: CustomerNewEmitter, view: CustomerNewView },
  { emitter: CustomerFormEmitter, view: CustomerFormView },
  { emitter: CustomerDetailEmitter, view: CustomerDetailView },
  { emitter: SupplierListEmitter, view: SupplierListView },
  { emitter: SupplierDetailEmitter, view: SupplierDetailView },
  { emitter: SupplierOrderEmitter, view: SupplierOrderView },
  { emitter: SalesEmitter, view: SalesView },
  { emitter: SaleDetailEmitter, view: SaleDetailView },
  { emitter: PosEmitter, view: PosView },
  { emitter: PosPaymentEmitter, view: PosPaymentView },
  { emitter: PosReceiptEmitter, view: PosReceiptView },
  { emitter: CashEmitter, view: CashView },
  { emitter: CashWithdrawalEmitter, view: CashWithdrawalView },
  { emitter: CashClosingEmitter, view: CashClosingView },
  { emitter: CustomerPetsTabEmitter, view: CustomerPetsTabView },
  { emitter: CustomerHistoryTabEmitter, view: CustomerHistoryTabView },
  { emitter: CustomerDeleteEmitter, view: CustomerDeleteView },
  { emitter: PetListEmitter, view: PetListView },
  { emitter: PetRecordEmitter, view: PetRecordView },
  { emitter: PetSummaryTabEmitter, view: PetSummaryTabView },
  { emitter: PetDataTabEmitter, view: PetDataTabView },
  { emitter: PetVaccinesTabEmitter, view: PetVaccinesTabView },
  { emitter: PetNotesTabEmitter, view: PetNotesTabView },
  { emitter: PetWeightTabEmitter, view: PetWeightTabView },
  { emitter: PetPedigreeTabEmitter, view: PetPedigreeTabView },
  { emitter: PetPhotosTabEmitter, view: PetPhotosTabView },
  { emitter: ConfirmEmitter, view: ConfirmView },
  { emitter: AlertEmitter, view: AlertView },
]

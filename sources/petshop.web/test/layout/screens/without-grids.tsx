// The screens without a grid, over states that show what they can. A dialog of several steps is drawn at each.
import { AlertSeverity } from "@root/generated/contract/br/com/wdc/framework/cube/AlertSeverity"
import { AnimalSize } from "@root/generated/contract/br/com/wdc/petshop/api/pet/AnimalSize"
import { ReportNodeKind } from "@root/generated/contract/br/com/wdc/petshop/api/report/ReportNodeKind"
import { PaymentMethod } from "@root/generated/contract/br/com/wdc/petshop/api/sale/PaymentMethod"
import { ServiceCategory } from "@root/generated/contract/br/com/wdc/petshop/api/service/ServiceCategory"
import { Profile } from "@root/generated/contract/br/com/wdc/petshop/api/user/Profile"
import { TaxonKind } from "@root/generated/contract/presenter/restricted/breeds/TaxonKind"
import { CampaignEditorTab } from "@root/generated/contract/presenter/restricted/campaigns/editor/CampaignEditorTab"
import { CustomerDetailTab } from "@root/generated/contract/presenter/restricted/customers/detail/CustomerDetailTab"
import { DashboardCardKind } from "@root/generated/contract/presenter/restricted/dashboard/DashboardCardKind"
import { PetLayout } from "@root/generated/contract/presenter/restricted/pets/PetLayout"
import { PetTab } from "@root/generated/contract/presenter/restricted/petrecord/PetTab"
import { VaccineSummary } from "@root/generated/contract/presenter/restricted/petrecord/tabs/VaccineSummary"
import { GraphExtent } from "@root/generated/contract/presenter/restricted/products/categories/GraphExtent"
import { ProductDetailTab } from "@root/generated/contract/presenter/restricted/products/detail/ProductDetailTab"
import { MapMetric } from "@root/generated/contract/presenter/restricted/reports/MapMetric"
import { ReportTab } from "@root/generated/contract/presenter/restricted/reports/ReportTab"
import { SalesMetric } from "@root/generated/contract/presenter/restricted/reports/SalesMetric"
import type { Card } from "@root/generated/contract/presenter/restricted/schedule/Card"
import { ScheduleSpan } from "@root/generated/contract/presenter/restricted/schedule/ScheduleSpan"
import type { ScheduleNewState } from "@root/generated/contract/presenter/restricted/schedule/newvisit/ScheduleNewScope"
import { SettingsSection } from "@root/generated/contract/presenter/restricted/settings/SettingsSection"
import type { Element } from "solid-js"
import { ForgotPasswordScreen } from "@root/views/account/ForgotPasswordView"
import { SignInScreen } from "@root/views/account/SignInView"
import { BrowserScreen } from "@root/views/browser/BrowserView"
import { AddressFormScreen } from "@root/views/component/AddressFormView"
import { AlertScreen, ConfirmScreen } from "@root/views/dialog/DialogViews"
import { BreedsScreen } from "@root/views/restricted/breeds/BreedsView"
import { CampaignEditorScreen } from "@root/views/restricted/campaigns/CampaignEditorView"
import { CampaignsScreen } from "@root/views/restricted/campaigns/CampaignsView"
import { CashClosingScreen } from "@root/views/restricted/cash/CashClosingView"
import { CashScreen } from "@root/views/restricted/cash/CashView"
import { CashWithdrawalScreen } from "@root/views/restricted/cash/CashWithdrawalView"
import { CustomerDeleteScreen } from "@root/views/restricted/customers/CustomerDeleteView"
import { CustomerDetailScreen } from "@root/views/restricted/customers/CustomerDetailView"
import { CustomerFormScreen } from "@root/views/restricted/customers/CustomerFormView"
import { CustomerNewScreen } from "@root/views/restricted/customers/CustomerNewView"
import { CustomerPetsTabScreen } from "@root/views/restricted/customers/CustomerPetsTabView"
import {
  AlertsCardScreen,
  CampaignsCardScreen,
  GoalCardScreen,
  ProductsCardScreen,
  SalesCardScreen,
  ScheduleCardScreen,
} from "@root/views/restricted/dashboard/cards"
import { DashboardScreen } from "@root/views/restricted/dashboard/DashboardView"
import { PetDataTabScreen } from "@root/views/restricted/petrecord/PetDataTabView"
import { PetNotesTabScreen } from "@root/views/restricted/petrecord/PetNotesTabView"
import { PetPedigreeTabScreen } from "@root/views/restricted/petrecord/PetPedigreeTabView"
import { PetPhotosTabScreen } from "@root/views/restricted/petrecord/PetPhotosTabView"
import { PetRecordScreen } from "@root/views/restricted/petrecord/PetRecordView"
import { PetSummaryTabScreen } from "@root/views/restricted/petrecord/PetSummaryTabView"
import { PetListScreen } from "@root/views/restricted/pets/PetListView"
import { PosPaymentScreen } from "@root/views/restricted/pos/PosPaymentView"
import { PosReceiptScreen } from "@root/views/restricted/pos/PosReceiptView"
import { ProductCategoriesScreen } from "@root/views/restricted/products/ProductCategoriesView"
import { ProductDetailScreen } from "@root/views/restricted/products/ProductDetailView"
import { ProductImportScreen } from "@root/views/restricted/products/ProductImportView"
import { BasketReportScreen } from "@root/views/restricted/reports/BasketReportView"
import { ReferralsReportScreen } from "@root/views/restricted/reports/ReferralsReportView"
import { ReportsScreen } from "@root/views/restricted/reports/ReportsView"
import { SalesReportScreen } from "@root/views/restricted/reports/SalesReportView"
import { ServicesReportScreen } from "@root/views/restricted/reports/ServicesReportView"
import { TreeReportScreen } from "@root/views/restricted/reports/TreeReportView"
import { UnitsReportScreen } from "@root/views/restricted/reports/UnitsReportView"
import { ScheduleNewScreen } from "@root/views/restricted/schedule/ScheduleNewView"
import { ScheduleScreen } from "@root/views/restricted/schedule/ScheduleView"
import { ScheduleVisitScreen } from "@root/views/restricted/schedule/ScheduleVisitView"
import { SectionScreen } from "@root/views/restricted/SectionView"
import { ServiceNewScreen } from "@root/views/restricted/services/ServiceNewView"
import { AppearanceSectionScreen } from "@root/views/restricted/settings/AppearanceSectionView"
import { HoursSectionScreen } from "@root/views/restricted/settings/HoursSectionView"
import { SettingsScreen } from "@root/views/restricted/settings/SettingsView"
import { SettingsUserScreen } from "@root/views/restricted/settings/SettingsUserView"
import { UnitSectionScreen } from "@root/views/restricted/settings/UnitSectionView"
import { StockMovementScreen } from "@root/views/restricted/stock/StockMovementView"
import { RootScreen } from "@root/views/root/RootView"
import { TourScreen } from "@root/views/tour/TourView"
import { day } from "../../support"
import { customerPicker, inShell, nothing, periodPicker, productPicker, type Screen, send } from "./shell"
import { CUSTOMER, PET } from "./with-grids"

const SIZES = Object.values(AnimalSize)
const METHODS = Object.values(PaymentMethod)
const CATEGORIES = Object.values(ServiceCategory).map((id) => ({ id, color: "#4f9bd9" }))
const DOG = [{ id: "dog", name: "Dog" }]
const UNITS = [{ id: 1, name: "São Paulo", state: "SP" }, { id: 2, name: "Campinas", state: "SP" }]

const address = () => (
  <AddressFormScreen scope={{ cep: "01310100", street: "Av. Paulista", number: "1000", district: "Bela Vista", city: "São Paulo", state: "SP" }} send={send} />
)

const customerForm = () => (
  <CustomerFormScreen
    scope={{ name: "Ana", cpf: "52998224725", phone: "11912345678", marketing: true, unitId: 1, units: UNITS, addressViewId: "address", referrerViewId: "referrer", dirty: true }}
    send={send}
    draw={(id) => (id === "address" ? address() : customerPicker())}
  />
)

const customer = (tab: CustomerDetailTab, body: () => Element) =>
  inShell(() => <CustomerDetailScreen scope={{ customer: 7, card: CUSTOMER, tab, tabBodyViewId: "tab", canDelete: true }} send={send} draw={body} />)

const pet = (recordTab: PetTab, body: () => Element) =>
  inShell(() => (
    <PetRecordScreen scope={{ origin: { key: "sections.pets" }, petId: 7, header: PET, canOpenCustomer: true, recordTab, tabBodyViewId: "tab" }} send={send} draw={body} />
  ))

const report = (tab: ReportTab, body: () => Element) =>
  inShell(() => (
    <ReportsScreen
      scope={{ tab, periodPickerViewId: "period", bodyViewId: "body", unitName: "São Paulo" }}
      send={send}
      draw={(id) => (id === "period" ? periodPicker() : body())}
    />
  ))

const settings = (section: SettingsSection, body: () => Element) =>
  inShell(() => (
    <SettingsScreen
      scope={{ section, unitViewId: "s", hoursViewId: "s", appearanceViewId: "s", usersViewId: "s", unitName: "Centro" }}
      send={send}
      draw={body}
    />
  ))

const TREE = {
  id: "root",
  kind: ReportNodeKind.ROOT,
  name: "",
  value: 10000,
  children: [
    { id: "c1", kind: ReportNodeKind.CATEGORY, name: "Rações", value: 7500, customers: 12, children: [{ id: "p9", kind: ReportNodeKind.PRODUCT, name: "Ração", value: 7500, children: [] }] },
    { id: "c2", kind: ReportNodeKind.CATEGORY, name: "Brinquedos", value: 2500, children: [] },
  ],
}

const VISIT: Card = {
  id: 7, petId: 3, petName: "Rex", customerName: "Maria", professionalName: "Natália", serviceNames: ["Banho"], start: "2027-01-11T09:00", end: "2027-01-11T10:00",
  startMinute: 540, endMinute: 600, lane: 0, lanes: 1, status: "SCHEDULED", color: "#e0803a", price: 15000, notes: "", movable: true, steps: ["CONFIRMED", "IN_PROGRESS", "CANCELLED"],
}

const schedule = (view: ScheduleSpan, days: string[]) =>
  inShell(() => (
    <ScheduleScreen
      scope={{
        today: day("2027-01-11"), view, dayStart: 480, dayEnd: 1080, reminders: [{ ...VISIT, id: 8 }], remindersOpen: true, canFilterProfessional: true, canCreate: true, total: 12, cancelled: 2,
        columns: days.map((date, i) => ({ id: date, title: "Natália", profile: "VETERINARIAN", day: date, professionalId: 14, today: i === 0, cards: i ? [] : [VISIT] })),
        lodging: [{ ...VISIT, id: 9 }], professionals: [{ id: 14, name: "Natália", profile: "VETERINARIAN" }], kinds: CATEGORIES,
      }}
      send={send}
    />
  ))

const WIZARD: ScheduleNewState = {
  reachable: 5, customerPickerViewId: "picker", customer: 5, customerName: "Maria", customerPhone: "11912345678", pets: [PET], pet: 7,
  serviceChoices: [{ id: 1, name: "Consulta", category: "CONSULTATION", minutes: 30, price: 15000 }, { id: 2, name: "Banho", category: "BATH", minutes: 60, price: 6000 }],
  services: [1], date: day("2027-01-11"), today: day("2027-01-04"), professionalChoices: [{ id: 14, name: "Natália" }],
  slotGroups: [{ professionalId: 14, professionalName: "Natália", starts: ["2027-01-11T09:00", "2027-01-11T09:15"] }],
  start: "2027-01-11T09:00", end: "2027-01-11T09:30", professional: 14, professionalName: "Natália",
}

const CLOSING = {
  opening: 20000, cashSales: 5600, topUps: 5000, withdrawals: 3000, expected: 27600, methods: METHODS.map((method) => ({ method, amount: 5600 })),
  denominations: [20000, 10000, 5000, 2000, 1000, 500, 200, 100, 50, 25, 10, 5], counts: [1, 0, 3], counted: 27350, difference: -250, canConfirm: true,
}

const PAYMENT = { sale: 42, methods: METHODS, total: 2800, itemCount: 2, customerName: "Maria", maxInstallments: 6, canConfirm: true }

const CARD = { first: false, last: false, loading: false }

/** One screen by each of `values`, named after it. */
const each = <T,>(name: string, values: readonly T[], view: (value: T) => () => Element): Record<string, Screen> =>
  Object.fromEntries(values.map((value) => [`${name} (${String(value)})`, { view: view(value) }]))

export const WITHOUT_GRIDS: Record<string, Screen> = {
  // the page
  "the sign-in": {
    view: () => (
      <SignInScreen scope={{ login: "ana", demoPassword: "petshop", demoUsers: Object.values(Profile).map((profile) => ({ login: "ana", profile })) }} send={send} />
    ),
  },
  "the forgotten password": { view: () => <ForgotPasswordScreen scope={{ login: "ana" }} send={send} /> },
  ...each("the tour", [1, 2, 3, 4, 5, 6], (page) => () => <TourScreen scope={{ page, pageCount: 6 }} send={send} />),
  "a confirmation": { view: () => <ConfirmScreen scope={{ title: { key: "sales.detail.cancelTitle" }, message: { key: "sales.detail.cancelText" } }} send={send} /> },
  ...each("an alert", Object.values(AlertSeverity), (severity) => () => <AlertScreen scope={{ severity, message: { key: "sales.detail.cancelText" } }} send={send} />),
  "the page with the connection lost": {
    view: () => (
      <BrowserScreen
        scope={{ contentViewId: "root", error: { numAttempt: 3, delay: 5000 } } as never}
        send={send}
        connection={{ connect: nothing, isStopped: () => false } as never}
        draw={() => <RootScreen scope={{ errorMessage: { key: "schedule.loadFailed" }, errorSeq: 1 }} draw={nothing} />}
      />
    ),
  },
  "a section": { view: inShell(() => <SectionScreen scope={{ section: "stock", title: { key: "sections.stock" }, unitId: 1 }} />) },

  // the dashboard
  "the dashboard": {
    view: inShell(() => (
      <DashboardScreen
        scope={{ date: day("2027-01-04"), periodPickerViewId: "period", cardsViewIds: ["schedule", "sales", "goal", "campaigns", "products", "alerts"], hidden: Object.values(DashboardCardKind), isDefault: false }}
        send={send}
        draw={(id) => {
          switch (id) {
            case "period":
              return periodPicker()
            case "schedule":
              return (
                <ScheduleCardScreen
                  scope={{ ...CARD, today: day("2027-01-04"), total: 30, done: 10, inProgress: 4, upcoming: 12, cancelled: 4, occupancy: 0.5, next: [{ id: 7, start: "2027-01-04T10:00", petName: "Rex", customerName: "Maria", serviceNames: ["Banho"], professionalName: "Sandra" }] }}
                  send={send}
                />
              )
            case "sales":
              return <SalesCardScreen scope={{ ...CARD, revenue: 1234500, ticket: 12300, count: 100, period: "DAYS7", daily: [{ date: "2027-01-03", revenue: 5000, count: 2 }, { date: "2027-01-04", revenue: 7000, count: 3 }] }} send={send} />
            case "goal":
              return <GoalCardScreen scope={{ ...CARD, monthly: 10000000, achieved: 2500000 }} send={send} />
            case "campaigns":
              return <CampaignsCardScreen scope={{ ...CARD, banners: [{ id: 1, title: "Vacinas" }, { id: 2, title: "Banho" }] }} send={send} />
            case "products":
              return <ProductsCardScreen scope={{ ...CARD, products: [{ id: 1, name: "Osso", shortName: "Osso", quantity: 12, revenue: 18000, weight: 1 }] }} send={send} />
            default:
              return <AlertsCardScreen scope={{ ...CARD, lowStock: 40, expiring: 7 }} send={send} />
          }
        }}
      />
    )),
  },

  // the schedule
  "the schedule, a day": { view: schedule(ScheduleSpan.DAY, ["2027-01-11"]) },
  "the schedule, a week": { view: schedule(ScheduleSpan.WEEK, ["2027-01-11", "2027-01-12", "2027-01-13", "2027-01-14", "2027-01-15", "2027-01-16", "2027-01-17"]) },
  ...each("a new booking, its step", [1, 2, 3, 4, 5], (step) => () => <ScheduleNewScreen scope={{ ...WIZARD, step }} send={send} draw={customerPicker} />),
  "a visit": {
    view: () => (
      <ScheduleVisitScreen
        scope={{
          visit: 7, petId: 3, petName: "Rex", customerName: "Maria", professionalName: "Natália", serviceNames: ["Consulta"], start: "2027-01-11T09:00", end: "2027-01-11T09:30", status: "SCHEDULED", price: 15000,
          notes: "", notesDraft: "Trazer a carteira", timeline: [{ status: "SCHEDULED", at: "2027-01-04T10:12", who: "Bruno", note: "" }], steps: ["CONFIRMED", "IN_PROGRESS", "READY", "PICKED_UP", "CANCELLED"], canEdit: true,
        }}
        send={send}
      />
    ),
  },

  // the customers
  "a new customer": { view: inShell(() => <CustomerNewScreen scope={{ formViewId: "form" }} send={send} draw={customerForm} />) },
  "a customer's data": { view: customer(CustomerDetailTab.DATA, customerForm) },
  "a customer's pets": { view: customer(CustomerDetailTab.PETS, () => <CustomerPetsTabScreen scope={{ pets: [PET], canCreate: true }} send={send} />) },
  "deleting a customer": { view: () => <CustomerDeleteScreen scope={{ question: { key: "sales.detail.cancelText" }, allowed: true }} send={send} /> },

  // the pets
  "the pets' cards": {
    view: inShell(() => <PetListScreen scope={{ view: PetLayout.CARDS, page: 1, pageSize: 24, total: 1, pets: [PET], canCreate: true }} send={send} />),
  },
  "a pet's summary": {
    view: pet(PetTab.SUMMARY, () => (
      <PetSummaryTabScreen scope={{ pet: { ...PET, coat: "Golden", allergies: "", weightGrams: 31_000, weightDate: "2025-12-01" }, vaccines: VaccineSummary.NEXT, nextVaccine: "V10", nextDate: "2025-12-20", overdue: true }} />
    )),
  },
  "a pet's data": {
    view: pet(PetTab.DATA, () => (
      <PetDataTabScreen
        scope={{ name: "Rex", speciesId: "dog", speciesOptions: DOG, breedId: 4, breeds: [{ id: 4, name: "Labrador" }], size: "M", sex: "M", birth: day("2020-01-15"), neutered: true, customerName: "Ana", dirty: true }}
        send={send}
        draw={customerPicker}
      />
    )),
  },
  "a new pet": {
    view: pet(PetTab.DATA, () => (
      <PetDataTabScreen scope={{ isNew: true, speciesOptions: DOG, breeds: [], size: "M", sex: "M", customerPickerViewId: "picker", dirty: true }} send={send} draw={customerPicker} />
    )),
  },
  "a pet's medical notes": {
    view: pet(PetTab.MEDICAL_NOTES, () => (
      <PetNotesTabScreen
        scope={{ canWrite: true, draft: "<p>Otite</p>", draftAttachments: [{ id: 8, name: "a.pdf", type: "application/pdf" }], notes: [{ id: 1, date: "2025-11-20", vetName: "Carla", html: "<p>Otite</p>", attachments: [{ id: 9, name: "b.pdf", type: "application/pdf" }] }] }}
        send={send}
      />
    )),
  },
  "a pet's pedigree": {
    view: pet(PetTab.PEDIGREE, () => (
      <PetPedigreeTabScreen
        scope={{ knownCount: 2, tree: { path: "", petId: 7, name: "Rex", sex: "M", parents: [{ path: "f", petId: 8, name: "Thor", sex: "M" }, { path: "m" }] }, offspring: [{ petId: 9, name: "Bidu", sex: "M" }] }}
        send={send}
      />
    )),
  },
  "a pet's photos": {
    view: pet(PetTab.PHOTOS, () => (
      <PetPhotosTabScreen scope={{ canUpload: true, mainPhotoId: 1, photos: [{ id: 1, name: "a.png", type: "image/png" }, { id: 2, name: "b.png", type: "image/png" }] }} send={send} />
    )),
  },

  // the sales and the cash register
  ...each("the payment", METHODS, (method) => () => <PosPaymentScreen scope={{ ...PAYMENT, method, received: "50,00" }} send={send} />),
  "the payment, authorizing": { view: () => <PosPaymentScreen scope={{ ...PAYMENT, method: "CREDIT", authorizing: true, progress: 0.5 }} send={send} /> },
  "the receipt": { view: () => <PosReceiptScreen scope={{ receiptSale: 42, html: "<!doctype html><html lang='en'><title>-</title><h1>Patas</h1></html>" }} send={send} /> },
  "the cash register, to open": {
    view: inShell(() => <CashScreen scope={{ day: day("2026-12-28"), today: day("2026-12-28"), status: "NO_REGISTER", canOperate: true }} send={send} />),
  },
  "a cash movement": { view: () => <CashWithdrawalScreen scope={{ kind: "WITHDRAWAL", amount: "50,00", drawer: 27600, after: 22600, canSave: true }} send={send} /> },
  ...each("the cash closing, its step", [1, 2, 3, 4], (step) => () => <CashClosingScreen scope={{ ...CLOSING, step }} send={send} />),

  // the services, the products and the stock
  "a new service": {
    view: () => <ServiceNewScreen scope={{ name: "Banho", category: "BATH", minutes: "60", sizes: SIZES, prices: ["50", "60", "70", "80"], categories: CATEGORIES }} send={send} />,
  },
  "a product's data": {
    view: inShell(() => (
      <ProductDetailScreen
        scope={{
          product: 7, tab: ProductDetailTab.DATA, canWrite: true, sku: "PC-00007", title: "Bola", categoryPath: ["Brinquedos"], stockTotal: 3, stockStatus: "LOW", name: "Bola", price: "29.90", cost: "12.00", active: true,
          categoryId: 2, supplierId: 1, margin: 5987, dirty: true, categoryOptions: [{ id: 2, label: "Brinquedos" }], supplierOptions: [{ id: 1, label: "Pet" }],
        }}
        send={send}
      />
    )),
  },
  "the products' import, to choose": { view: () => <ProductImportScreen scope={{ phase: "CHOOSING", template: { name: "a.csv", url: "a" } }} send={send} save={nothing} /> },
  "the products' import, running": { view: () => <ProductImportScreen scope={{ phase: "IMPORTING", fileName: "a.csv", progress: 0.5, rows: 50, total: 100 }} send={send} save={nothing} /> },
  "the products' import, done": { view: () => <ProductImportScreen scope={{ phase: "DONE", fileName: "a.csv", created: 2, updated: 1, errors: [{ line: 4, message: "SKU" }] }} send={send} save={nothing} /> },
  "the products' import, failed": { view: () => <ProductImportScreen scope={{ phase: "FAILED", fileName: "a.csv", failure: { key: "schedule.loadFailed" } }} send={send} save={nothing} /> },
  "the product categories": {
    view: inShell(() => (
      <ProductCategoriesScreen
        scope={{
          canWrite: true, dirty: true, items: [{ id: 1, name: "Cães", count: 30 }, { id: 2, parentId: 1, name: "Brinquedos", count: 0 }], focus: 2, graphView: GraphExtent.BRANCH, graph: { concepts: [], links: [], positioned: true },
          name: "Brinquedos", attributes: "Cor", parentId: 1, parentOptions: [{ path: "" }, { id: 1, path: "Cães" }], relations: [{ kind: "COMPATIBLE_WITH", targetId: 1, targetName: "Cães" }, { kind: "IS_A", targetId: 1, targetName: "Cães" }], focusCount: 0, canDelete: true,
        }}
        send={send}
      />
    )),
  },
  "a stock movement, to pick": { view: () => <StockMovementScreen scope={{ pickerViewId: "picker", kinds: ["IN", "OUT", "ADJUSTMENT"], kind: "IN" }} send={send} draw={productPicker} /> },
  "a stock movement": {
    view: () => (
      <StockMovementScreen
        scope={{ product: 1, productName: "Osso", sku: "A-1", unitName: "Paulista", current: 3, minimum: 5, kinds: ["IN", "OUT", "ADJUSTMENT"], kind: "IN", quantity: "2", after: 5, canSave: true, recent: [{ id: 1, at: "2026-12-20T14:05", kind: "ADJUSTMENT", quantity: 2 }] }}
        send={send}
        draw={productPicker}
      />
    ),
  },

  // the campaigns
  campaigns: {
    view: inShell(() => (
      <CampaignsScreen
        scope={{
          page: 2, pageSize: 12, total: 30, units: [{ id: 1, name: "São Paulo" }],
          rows: (["DRAFT", "SCHEDULED", "SENT"] as const).map((status, i) => ({ id: i, title: "Verão", status, recipientCount: 2400, audience: { speciesId: "dog", speciesName: "Dog", unitId: 1, marketing: true } })),
        }}
        send={send}
      />
    )),
  },
  ...each("a campaign's editor", [CampaignEditorTab.CONTENT, CampaignEditorTab.PREVIEW], (tab) => () => (
    <CampaignEditorScreen scope={{ campaignId: 9, tab, status: "DRAFT", subject: "Verão", html: "<p>Oi</p>", marketing: true, units: [{ id: 1, name: "São Paulo" }], speciesOptions: DOG }} send={send} />
  )),

  // the reports
  "the sales' report": {
    view: report(ReportTab.SALES, () => (
      <SalesReportScreen
        scope={{
          ready: true, metric: SalesMetric.REVENUE, total: 12345, units: [{ id: 1, name: "São Paulo" }], days: [{ date: "2027-01-03", values: [1000] }, { date: "2027-01-04", values: [2000] }],
          methods: METHODS.map((label) => ({ label, value: 100 })), sellers: [{ label: "Elisa", value: 100 }],
        }}
        send={send}
      />
    )),
  },
  "the units' report": {
    view: report(ReportTab.UNITS, () => <UnitsReportScreen scope={{ ready: true, metric: MapMetric.REVENUE, states: [{ state: "SP", customers: 10, revenue: 100000 }] }} send={send} />),
  },
  "the services' report": {
    view: report(ReportTab.SERVICES, () => <ServicesReportScreen scope={{ ready: true, revenue: TREE, categories: ["BATH", "GROOMING"], weeks: [{ week: "2027-01-04", counts: [3, 4] }] }} send={send} />),
  },
  ...each("the report", [ReportTab.PETS, ReportTab.CATALOG, ReportTab.TOP, ReportTab.STOCK], (kind) => report(kind, () => <TreeReportScreen scope={{ ready: true, kind, tree: TREE }} send={send} />)),
  "the referrals' report": {
    view: report(ReportTab.REFERRALS, () => <ReferralsReportScreen scope={{ ready: true, links: 1, people: 2, shown: 2, nodes: [], top: [{ name: "Ana", referrals: 2 }] }} send={send} />),
  },
  "the baskets' report": { view: report(ReportTab.BASKET, () => <BasketReportScreen scope={{ ready: true, nodes: [], centerName: "Osso" }} send={send} />) },

  // the breeds and the settings
  "the breeds": {
    view: inShell(() => (
      <BreedsScreen
        scope={{
          tree: { id: "root", name: "", pets: 30, kind: TaxonKind.ROOT, children: [{ id: "s:dog", name: "Cão", pets: 30, kind: TaxonKind.SPECIES, children: [{ id: "g:dog:C", name: "Companhia", pets: 30, kind: TaxonKind.GROUP, children: [{ id: "b:12", name: "Poodle", pets: 30, kind: TaxonKind.BREED, children: [] }] }] }] },
          speciesCount: 1, breedCount: 1, petCount: 30, breedId: 12, centerId: "b:12", focusName: "Poodle", focusSpecies: "Cão", focusGroup: "Companhia", focusPets: 30, focusShare: 100, focusGroupPets: 30,
        }}
        send={send}
      />
    )),
  },
  "the unit's settings": { view: settings(SettingsSection.UNIT, () => <UnitSectionScreen scope={{ ready: true, name: "Centro", city: "São Paulo", state: "SP", goal: "100.000,00" }} send={send} />) },
  "the hours' settings": {
    view: settings(SettingsSection.HOURS, () => (
      <HoursSectionScreen scope={{ ready: true, days: [0, 1, 2, 3, 4, 5, 6].map((weekday) => ({ weekday, open: weekday > 0, start: "08:00", end: "18:00" })), holidays: ["2027-01-25"] }} send={send} today="2027-01-04" />
    )),
  },
  "the appearance's settings": {
    view: settings(SettingsSection.APPEARANCE, () => <AppearanceSectionScreen scope={{ ready: true, theme: "LIGHT", density: "COMFORTABLE", fontSize: 14, fontFamily: "THEME", language: "pt-BR" }} send={send} />),
  },
  "a user's settings": {
    view: () => <SettingsUserScreen scope={{ userId: 7, name: "Ana", login: "ana", profile: "MANAGER", units: [{ id: 1, name: "Centro", checked: true }] }} send={send} />,
  },
}

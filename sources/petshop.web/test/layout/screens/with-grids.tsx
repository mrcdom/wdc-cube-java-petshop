// The screens with a grid, over states that show what they can: every action allowed, something changed, rows to act on.
import { AnimalSize } from "@root/generated/contract/br/com/wdc/petshop/api/pet/AnimalSize"
import { Sex } from "@root/generated/contract/br/com/wdc/petshop/api/pet/Sex"
import { StockGrouping } from "@root/generated/contract/br/com/wdc/petshop/api/stock/StockGrouping"
import { CampaignEditorTab } from "@root/generated/contract/presenter/restricted/campaigns/editor/CampaignEditorTab"
import { CustomerDetailTab } from "@root/generated/contract/presenter/restricted/customers/detail/CustomerDetailTab"
import { PetLayout } from "@root/generated/contract/presenter/restricted/pets/PetLayout"
import { PetTab } from "@root/generated/contract/presenter/restricted/petrecord/PetTab"
import { ProductDetailTab } from "@root/generated/contract/presenter/restricted/products/detail/ProductDetailTab"
import { SettingsSection } from "@root/generated/contract/presenter/restricted/settings/SettingsSection"
import { CampaignEditorScreen } from "@root/views/restricted/campaigns/CampaignEditorView"
import { CashScreen } from "@root/views/restricted/cash/CashView"
import { CustomerDetailScreen } from "@root/views/restricted/customers/CustomerDetailView"
import { CustomerHistoryTabScreen } from "@root/views/restricted/customers/CustomerHistoryTabView"
import { CustomerListScreen } from "@root/views/restricted/customers/CustomerListView"
import { PetRecordScreen } from "@root/views/restricted/petrecord/PetRecordView"
import { PetVaccinesTabScreen } from "@root/views/restricted/petrecord/PetVaccinesTabView"
import { PetWeightTabScreen } from "@root/views/restricted/petrecord/PetWeightTabView"
import { PetListScreen } from "@root/views/restricted/pets/PetListView"
import { PosScreen } from "@root/views/restricted/pos/PosView"
import { ProductDetailScreen } from "@root/views/restricted/products/ProductDetailView"
import { ProductListScreen } from "@root/views/restricted/products/ProductListView"
import { ProductSearchBoxScreen } from "@root/views/restricted/products/ProductSearchBoxView"
import { SaleDetailScreen } from "@root/views/restricted/sales/SaleDetailView"
import { SalesScreen } from "@root/views/restricted/sales/SalesView"
import { ServicesScreen } from "@root/views/restricted/services/ServicesView"
import { SettingsScreen } from "@root/views/restricted/settings/SettingsView"
import { UsersSectionScreen } from "@root/views/restricted/settings/UsersSectionView"
import { StockCountScreen } from "@root/views/restricted/stock/StockCountView"
import { StockScreen } from "@root/views/restricted/stock/StockView"
import { SupplierDetailScreen } from "@root/views/restricted/suppliers/SupplierDetailView"
import { SupplierListScreen } from "@root/views/restricted/suppliers/SupplierListView"
import { SupplierOrderScreen } from "@root/views/restricted/suppliers/SupplierOrderView"
import { day } from "../../support"
import { customerPicker, inShell, nothing, periodPicker, productPicker, type Screen, send } from "./shell"

export const PET = { id: 7, name: "Rex", speciesId: "dog", speciesName: "Dog", breedName: "Labrador", sex: Sex.M, size: AnimalSize.L, birth: "2020-01-15", neutered: true, customerId: 7, customerName: "Ana Souza" }

export const CUSTOMER = { id: 7, name: "Ana Souza", cpf: "52998224725", phone: "11912345678", email: "ana@petmail.example", unitName: "Campinas", petCount: 2, situation: "DEBTOR" as const, balance: -12050, createdAt: "2024-02-03T10:15", marketing: true }

const SIZES = Object.values(AnimalSize)

export const WITH_GRIDS: Record<string, Screen> = {
  "the customers' list": {
    grids: 1,
    view: inShell(() => (
      <CustomerListScreen
        scope={{
          search: "ana", situation: "DEBTOR", unit: 2, page: 2, pageSize: 25, total: 1204, rows: [CUSTOMER], canCreate: true,
          situationCounts: [{ situation: "ACTIVE", count: 1000 }, { situation: "INACTIVE", count: 104 }, { situation: "DEBTOR", count: 100 }],
          units: [{ id: 2, name: "Campinas", count: 300 }],
        }}
        send={send}
      />
    )),
  },
  "a customer's history": {
    grids: 1,
    view: inShell(() => (
      <CustomerDetailScreen
        scope={{ customer: 7, card: CUSTOMER, tab: CustomerDetailTab.HISTORY, tabBodyViewId: "tab", canDelete: true }}
        send={send}
        draw={() => (
          <CustomerHistoryTabScreen
            scope={{ events: [{ key: "a1", at: "2026-01-10T09:30", kind: "VISIT", petName: "Rex", serviceNames: ["Bath"], professionalName: "Davi", methods: [], visitStatus: "PICKED_UP", amount: 9000 }], spent: 15990, visitCount: 1, lastVisit: "2026-01-10T09:30" }}
            send={send}
          />
        )}
      />
    )),
  },
  "the pets' list": {
    grids: 1,
    view: inShell(() => (
      <PetListScreen
        scope={{
          view: PetLayout.GRID, page: 2, pageSize: 25, total: 3600, pets: [PET], canCreate: true, species: "dog", size: "M",
          speciesCounts: [{ code: "dog", name: "Dog", count: 2100 }],
          sizeCounts: SIZES.map((code) => ({ code, name: "", count: 900 })),
        }}
        send={send}
      />
    )),
  },
  "a pet's vaccines": {
    grids: 1,
    view: inShell(() => (
      <PetRecordScreen
        scope={{ origin: { key: "sections.pets" }, petId: 7, header: PET, canOpenCustomer: true, recordTab: PetTab.VACCINES, tabBodyViewId: "tab" }}
        send={send}
        draw={() => (
          <PetVaccinesTabScreen
            scope={{
              rows: [{ key: "v1", id: 1, name: "V10", date: "2025-01-10", batch: "L1", next: "2025-06-01", status: "OVERDUE" }],
              dirty: true, editing: "v1", editName: "V10", editDate: day("2025-01-10"), editBatch: "L1",
            }}
            send={send}
          />
        )}
      />
    )),
  },
  "a pet's weight": {
    grids: 1,
    view: inShell(() => (
      <PetRecordScreen
        scope={{ origin: { key: "sections.pets" }, petId: 7, header: PET, canOpenCustomer: true, recordTab: PetTab.WEIGHT, tabBodyViewId: "tab" }}
        send={send}
        draw={() => (
          <PetWeightTabScreen
            scope={{ points: [{ date: "2025-01-01", grams: 30_000 }, { date: "2025-03-01", grams: 31_200 }], newDate: day("2025-04-01"), newKg: "31.5" }}
            send={send}
          />
        )}
      />
    )),
  },
  "the point of sale": {
    grids: 1,
    view: inShell(() => (
      <PosScreen
        scope={{
          sale: 42, size: "M", total: 2800, canCheckout: true, searched: "osso",
          lines: [{ key: "0", kind: "PRODUCT", refId: 1, name: "Osso", quantity: 2, price: 1500, discount: 200, subtotal: 2800 }],
          results: [
            { key: "p1", kind: "PRODUCT", refId: 1, name: "Osso", sku: "FF-1", category: "Toys", price: 1500, stock: 4, available: true },
            { key: "p2", kind: "PRODUCT", refId: 2, name: "Osso grande", sku: "FF-2", category: "Toys", price: 2500, stock: 0, available: false },
          ],
          shortcuts: [{ refId: 3, name: "Banho", category: "BATH", color: "#4f9bd9", price: 6000 }],
          customerPickerViewId: "picker",
        }}
        send={send}
        draw={customerPicker}
      />
    )),
  },
  "the sales": {
    grids: 1,
    view: inShell(() => (
      <SalesScreen
        scope={{
          periodPickerViewId: "period", period: "DAYS30", page: 2, pageSize: 25, total: 60, sum: 12000,
          methods: ["CASH", "PIX", "DEBIT", "CREDIT", "ON_ACCOUNT"], sellers: [{ id: 5, name: "Elisa" }],
          rows: [{ id: 981, at: "2026-12-20T14:05", sellerName: "Elisa", itemCount: 3, methods: ["CREDIT"], installments: 3, status: "PAID", total: 12000 }],
        }}
        send={send}
        draw={periodPicker}
        save={nothing}
      />
    )),
  },
  "a sale": {
    grids: 1,
    view: () => (
      <SaleDetailScreen
        scope={{
          sale: 981, at: "2026-12-20T14:05", unitName: "Curitiba", sellerName: "Elisa", status: "PAID", total: 9500, canCancel: true,
          items: [{ kind: "PRODUCT", refId: 1, name: "Bone", quantity: 2, price: 5000, discount: 500, subtotal: 9500 }],
          payments: [{ method: "CREDIT", amount: 9500, installments: 3 }],
        }}
        send={send}
      />
    ),
  },
  "the cash register": {
    grids: 2,
    view: inShell(() => (
      <CashScreen
        scope={{
          day: day("2026-12-28"), today: day("2026-12-28"), status: "OPEN", canOperate: true,
          opening: 20000, cashSales: 5600, topUps: 5000, withdrawals: 3000, expected: 27600, saleCount: 3,
          methods: [{ method: "CASH", amount: 5600 }, { method: "ON_ACCOUNT", amount: 1200 }],
          movements: [{ key: "0", at: "2026-12-28T10:15", kind: "WITHDRAWAL", amount: -3000, note: "" }],
          history: [{ date: "2026-12-27", open: false, saleCount: 40, opening: 20000, expected: 90000, closing: 89750, difference: -250 }],
        }}
        send={send}
      />
    )),
  },
  services: {
    grids: 1,
    view: inShell(() => (
      <ServicesScreen
        scope={{
          tabs: [{ count: 12 }, ...(["BATH", "GROOMING", "BATH_GROOMING", "BEAUTY_CARE", "CONSULTATION", "VACCINATION", "BOARDING"] as const).map((category) => ({ category, color: "#4f9bd9", count: 2 }))],
          category: "BATH", sizes: SIZES, pendingCount: 1, pendingServices: 1, adjust: "5",
          rows: [{ id: 1, name: "Banho", category: "BATH", color: "#4f9bd9", minutes: 90, prices: [5000, 6000, 7000, 8000], changed: ["S"] }],
        }}
        send={send}
      />
    )),
  },
  "the products' list": {
    grids: 1,
    view: inShell(() => (
      <ProductListScreen
        scope={{
          searchBoxViewId: "box", category: 2, selectedTags: ["caes"], priceMin: 2000, priceMax: 4999, priceFloor: 0, priceCeiling: 60000,
          stock: "OUT_OF_STOCK", stockFilters: ["OK", "LOW", "OUT_OF_STOCK", "ALERT"],
          categories: [{ id: 1, name: "Cães", count: 30 }, { id: 2, parentId: 1, name: "Brinquedos", count: 12 }],
          tags: [{ tag: "caes", count: 12, selected: true, empty: false }, { tag: "super-premium", count: 0, selected: false, empty: true }],
          stockCounts: [{ status: "OK", count: 900 }, { status: "LOW", count: 200 }, { status: "OUT_OF_STOCK", count: 100 }, { status: "ALERT", count: 300 }],
          priceBuckets: [{ index: 0, min: 0, max: 1999, count: 4, selected: false }, { index: 1, min: 2000, max: 4999, count: 12, selected: true }],
          page: 2, pageSize: 25, pageSizes: [25, 50, 100], total: 1200, unitName: "Paulista", canWrite: true,
          rows: [{ id: 7, sku: "PC-00007", name: "Bola", categoryName: "Brinquedos", categoryPath: ["Brinquedos"], supplierName: "Pet", price: 2990, stock: 3, stockStatus: "LOW", active: true, tags: [] }],
        }}
        send={send}
        draw={() => <ProductSearchBoxScreen scope={{ search: "", suggestions: [] }} send={send} />}
      />
    )),
  },
  "a product's stock": {
    grids: 1,
    view: inShell(() => (
      <ProductDetailScreen
        scope={{
          product: 7, tab: ProductDetailTab.STOCK, title: "Bola", sku: "PC-00007", canWrite: true, active: true, stockTotal: 3, stockStatus: "LOW", categoryPath: ["Brinquedos"], dirty: true,
          levels: [{ unitId: 1, unitName: "Paulista", quantity: 3, minimum: 5, status: "LOW", batch: "" }],
        }}
        send={send}
      />
    )),
  },
  "the stock": {
    grids: 1,
    view: inShell(() => (
      <StockScreen
        scope={{
          unitName: "Paulista", productCount: 5000, totalValue: 123456, alertCount: 40, zeroCount: 7, group: StockGrouping.CATEGORY, page: 2, pageSize: 50, total: 150,
          rows: [{ productId: 1, sku: "A-1", productName: "Osso", categoryName: "Brinquedos", supplierName: "Pet", quantity: 3, minimum: 5, shortage: 2, status: "LOW", cost: 500, value: 1500, batch: "L1", expires: "2027-03-01", group: "Brinquedos" }],
          groups: [{ name: "Brinquedos", count: 12, quantity: 80, shortage: 2, value: 40000 }],
        }}
        send={send}
      />
    )),
  },
  "the stock count": {
    grids: 1,
    view: () => (
      <StockCountScreen
        scope={{
          categories: [{ id: 9, path: "Brinquedos", count: 2 }], category: 9, page: 1, pageSize: 2, total: 3, countedCount: 1, divergentCount: 1, balance: 2, canApply: true,
          rows: [{ productId: 1, sku: "A-1", productName: "Osso", categoryName: "Brinquedos", expected: 3, counted: 5, diff: 2 }],
        }}
        send={send}
      />
    ),
  },
  "the suppliers' list": {
    grids: 1,
    view: inShell(() => (
      <SupplierListScreen
        scope={{ search: "sabiá", page: 2, pageSize: 25, total: 60, rows: [{ id: 3, name: "Sabiá", cnpj: "48991582000141", contact: "Rita", phone: "11988887777", leadDays: 7, productCount: 29, openOrders: 2 }] }}
        send={send}
      />
    )),
  },
  "a supplier": {
    grids: 1,
    view: inShell(() => (
      <SupplierDetailScreen
        scope={{
          supplier: 3, title: "Sabiá", name: "Sabiá", cnpj: "48991582000141", leadDays: "7", productCount: 29, dirty: true, canSave: true, canDelete: true,
          contacts: [{ key: "c1", name: "Rita", phone: "11988887777", email: "rita@sabia.example" }],
          orders: [{ id: 42, createdAt: "2026-12-01T10:00", status: "SENT", units: 12, total: 15000 }],
        }}
        send={send}
      />
    )),
  },
  "a supplier's order": {
    grids: 1,
    view: () => (
      <SupplierOrderScreen
        scope={{
          order: 42, supplierName: "Sabiá", status: "DRAFT", unitName: "São Paulo", editable: true, canAdd: true, canSave: true, canSend: true, canReceive: true, dirty: true, quantity: "1", pickerViewId: "picker",
          items: [{ productId: 1, sku: "FF-1", productName: "Bone", quantity: 4, cost: 300 }],
        }}
        send={send}
        draw={productPicker}
      />
    ),
  },
  "a campaign's audience": {
    grids: 1,
    view: () => (
      <CampaignEditorScreen
        scope={{
          campaignId: 9, tab: CampaignEditorTab.AUDIENCE, status: "DRAFT", subject: "Verão", marketing: true, audienceTotal: 2400, testIds: [5],
          units: [{ id: 1, name: "São Paulo" }], speciesOptions: [{ id: "dog", name: "Dog" }],
          recipients: [{ id: 5, name: "Maria", email: "maria@petmail.example", unitName: "Campinas", situation: "INACTIVE", petCount: 1 }],
        }}
        send={send}
      />
    ),
  },
  "the settings' users": {
    grids: 1,
    view: inShell(() => (
      <SettingsScreen
        scope={{ section: SettingsSection.USERS, usersViewId: "users", unitName: "Centro" }}
        send={send}
        draw={() => <UsersSectionScreen scope={{ ready: true, rows: [{ id: 7, name: "Ana", login: "ana", profile: "MANAGER", units: ["Centro"] }] }} send={send} />}
      />
    )),
  },
}

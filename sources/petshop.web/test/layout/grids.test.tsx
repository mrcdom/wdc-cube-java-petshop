// The titles of the grids' columns, whole at 1440 px in each language: every screen with a grid, in the store's shell
// (its menu open, the narrowest the content gets) or in its dialog.
import type { Element } from "solid-js"
import { beforeAll, describe, expect, test } from "vitest"
import { AnimalSize } from "@root/generated/contract/br/com/wdc/petshop/api/pet/AnimalSize"
import { Sex } from "@root/generated/contract/br/com/wdc/petshop/api/pet/Sex"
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
import { RestrictedScreen } from "@root/views/restricted/RestrictedView"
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
import { day, draw, recorder } from "../support"
import { cropped, ready } from "./support"

/** Takes any event: what a view sends is its other tests'. */
const { send } = recorder<never>()
const nothing = () => null

/** A section's screen, where the store's shell draws it. */
const inShell = (screen: () => Element) => () => (
  <RestrictedScreen scope={{ menuExpanded: true, contentViewId: "content" }} send={send} draw={(id) => (id === "content" ? screen() : null)} />
)

const PET = { id: 7, name: "Rex", speciesId: "dog", speciesName: "Dog", breedName: "Labrador", sex: Sex.M, size: AnimalSize.L, birth: "2020-01-15", customerName: "Ana Souza" }

/** Each screen with a grid, and how many it has. */
const SCREENS: Record<string, { grids?: number; view: () => Element }> = {
  customers: {
    view: inShell(() => (
      <CustomerListScreen
        scope={{ page: 1, pageSize: 25, total: 1, rows: [{ id: 7, name: "Ana Souza", cpf: "52998224725", phone: "11912345678", email: "ana@petmail.example", unitName: "Campinas", petCount: 2, situation: "DEBTOR", balance: -12050 }] }}
        send={send}
      />
    )),
  },
  "a customer's history": {
    view: inShell(() => (
      <CustomerDetailScreen
        scope={{ customer: 7, card: { id: 7, name: "Ana Souza", situation: "ACTIVE" }, tab: CustomerDetailTab.HISTORY, tabBodyViewId: "tab" }}
        send={send}
        draw={() => (
          <CustomerHistoryTabScreen
            scope={{ events: [{ key: "a1", at: "2026-01-10T09:30", kind: "VISIT", petName: "Rex", serviceNames: ["Bath"], professionalName: "Davi", methods: [], visitStatus: "PICKED_UP", amount: 9000 }], spent: 0, visitCount: 1 }}
            send={send}
          />
        )}
      />
    )),
  },
  pets: { view: inShell(() => <PetListScreen scope={{ view: PetLayout.GRID, page: 1, pageSize: 25, total: 1, pets: [PET] }} send={send} />) },
  "a pet's vaccines": {
    view: inShell(() => (
      <PetRecordScreen
        scope={{ petId: 7, header: PET, recordTab: PetTab.VACCINES, tabBodyViewId: "tab" }}
        send={send}
        draw={() => <PetVaccinesTabScreen scope={{ rows: [{ key: "v1", id: 1, name: "V10", date: "2025-01-10", batch: "L1", next: "2025-06-01", status: "OVERDUE" }] }} send={send} />}
      />
    )),
  },
  "a pet's weight": {
    view: inShell(() => (
      <PetRecordScreen
        scope={{ petId: 7, header: PET, recordTab: PetTab.WEIGHT, tabBodyViewId: "tab" }}
        send={send}
        draw={() => <PetWeightTabScreen scope={{ points: [{ date: "2025-01-01", grams: 30_000 }, { date: "2025-03-01", grams: 31_200 }] }} send={send} />}
      />
    )),
  },
  "the point of sale": {
    view: inShell(() => (
      <PosScreen
        scope={{ sale: 42, size: "M", total: 2800, lines: [{ key: "0", kind: "PRODUCT", refId: 1, name: "Osso", quantity: 2, price: 1500, discount: 200, subtotal: 2800 }] }}
        send={send}
        draw={nothing}
      />
    )),
  },
  sales: {
    view: inShell(() => (
      <SalesScreen
        scope={{ page: 1, pageSize: 25, total: 1, sum: 12000, rows: [{ id: 981, at: "2026-12-20T14:05", sellerName: "Elisa", itemCount: 3, methods: ["CREDIT"], installments: 3, status: "PAID", total: 12000 }] }}
        send={send}
        draw={nothing}
        save={nothing}
      />
    )),
  },
  "a sale": {
    view: () => (
      <SaleDetailScreen
        scope={{ sale: 981, status: "PAID", total: 9500, items: [{ kind: "PRODUCT", refId: 1, name: "Bone", quantity: 2, price: 5000, discount: 500, subtotal: 9500 }], payments: [] }}
        send={send}
      />
    ),
  },
  "the cash register": {
    grids: 2,
    view: inShell(() => (
      <CashScreen
        scope={{
          day: day("2026-12-28"),
          today: day("2026-12-28"),
          status: "OPEN",
          movements: [{ key: "0", at: "2026-12-28T10:15", kind: "WITHDRAWAL", amount: -3000, note: "" }],
          history: [{ date: "2026-12-27", open: false, saleCount: 40, opening: 20000, expected: 90000, closing: 89750, difference: -250 }],
        }}
        send={send}
      />
    )),
  },
  services: {
    view: inShell(() => (
      <ServicesScreen
        scope={{ tabs: [{ count: 1 }], sizes: ["S", "M", "L", "XL"], rows: [{ id: 1, name: "Banho", category: "BATH", color: "#4f9bd9", minutes: 90, prices: [5000, 6000, 7000, 8000], changed: [] }] }}
        send={send}
      />
    )),
  },
  products: {
    view: inShell(() => (
      <ProductListScreen
        scope={{ page: 1, pageSize: 25, pageSizes: [25, 50], total: 1, unitName: "Paulista", rows: [{ id: 7, sku: "PC-00007", name: "Bola", categoryName: "Brinquedos", categoryPath: ["Brinquedos"], supplierName: "Pet", price: 2990, stock: 3, stockStatus: "LOW", active: true, tags: [] }] }}
        send={send}
        draw={nothing}
      />
    )),
  },
  "a product's stock": {
    view: inShell(() => (
      <ProductDetailScreen
        scope={{ product: 7, tab: ProductDetailTab.STOCK, title: "Bola", sku: "PC-00007", levels: [{ unitId: 1, unitName: "Paulista", quantity: 3, minimum: 5, status: "LOW", batch: "" }] }}
        send={send}
      />
    )),
  },
  stock: {
    view: inShell(() => (
      <StockScreen
        scope={{ unitName: "Paulista", page: 1, pageSize: 50, total: 1, rows: [{ productId: 1, sku: "A-1", productName: "Osso", categoryName: "Brinquedos", supplierName: "Pet", quantity: 3, minimum: 5, shortage: 2, status: "LOW", cost: 500, value: 1500, batch: "" }] }}
        send={send}
      />
    )),
  },
  "the stock count": {
    view: () => (
      <StockCountScreen
        scope={{ categories: [{ id: 9, path: "Brinquedos", count: 1 }], category: 9, page: 1, pageSize: 25, total: 1, rows: [{ productId: 1, sku: "A-1", productName: "Osso", categoryName: "Brinquedos", expected: 3, counted: 5, diff: 2 }] }}
        send={send}
      />
    ),
  },
  suppliers: {
    view: inShell(() => (
      <SupplierListScreen
        scope={{ page: 1, pageSize: 25, total: 1, rows: [{ id: 3, name: "Sabiá", cnpj: "48991582000141", contact: "Rita", phone: "11988887777", leadDays: 7, productCount: 29, openOrders: 2 }] }}
        send={send}
      />
    )),
  },
  "a supplier's orders": {
    view: inShell(() => (
      <SupplierDetailScreen
        scope={{ supplier: 3, title: "Sabiá", name: "Sabiá", contacts: [], orders: [{ id: 42, createdAt: "2026-12-01T10:00", status: "SENT", units: 12, total: 15000 }] }}
        send={send}
      />
    )),
  },
  "a supplier's order": {
    view: () => (
      <SupplierOrderScreen
        scope={{ order: 42, supplierName: "Sabiá", status: "DRAFT", editable: true, items: [{ productId: 1, sku: "FF-1", productName: "Bone", quantity: 4, cost: 300 }] }}
        send={send}
        draw={nothing}
      />
    ),
  },
  "a campaign's audience": {
    view: () => (
      <CampaignEditorScreen
        scope={{ campaignId: 9, tab: CampaignEditorTab.AUDIENCE, status: "DRAFT", audienceTotal: 1, testIds: [], units: [], recipients: [{ id: 5, name: "Maria", email: "maria@petmail.example", unitName: "Campinas", situation: "ACTIVE", petCount: 1 }] }}
        send={send}
      />
    ),
  },
  users: {
    view: inShell(() => (
      <SettingsScreen
        scope={{ section: SettingsSection.USERS, usersViewId: "users" }}
        send={send}
        draw={() => <UsersSectionScreen scope={{ ready: true, rows: [{ id: 7, name: "Ana", login: "ana", profile: "MANAGER", units: ["Centro"] }] }} send={send} />}
      />
    )),
  },
}

describe("the grids' columns", () => {
  beforeAll(ready)

  test.each(Object.entries(SCREENS))("%s: each title is whole", (_name, { grids = 1, view }) => {
    draw(view)
    expect(document.querySelectorAll("[role=table]"), "the grids drawn").toHaveLength(grids)
    const titles = [...document.querySelectorAll("[role=columnheader]")]
    const cut = titles.map((title) => ({ title: title.textContent, px: cropped(title) })).filter((each) => each.px > 0)
    expect(cut, "the titles cut, and by how much").toEqual([])
  })

  test("every grid of the views is drawn here", () => {
    const views = import.meta.glob<string>("../../src/views/**/*.tsx", { query: "?raw", import: "default", eager: true })
    const written = Object.values(views).reduce((sum, source) => sum + source.split("<DataGrid").length - 1, 0)
    const drawn = Object.values(SCREENS).reduce((sum, { grids = 1 }) => sum + grids, 0)
    expect(drawn).toBe(written)
  })
})

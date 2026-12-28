import { createStore, flush, reconcile } from "solid-js"
import { afterEach, beforeEach, describe, expect, test, vi } from "vitest"
import type { CustomerListState } from "@root/generated/contract/presenter/restricted/customers/list/CustomerListScope"
import type { CustomerFormState } from "@root/generated/contract/presenter/restricted/customers/form/CustomerFormScope"
import type { CustomerDetailState } from "@root/generated/contract/presenter/restricted/customers/detail/CustomerDetailScope"
import type { CustomerPetsTabState } from "@root/generated/contract/presenter/restricted/customers/detail/CustomerPetsTabScope"
import type { CustomerHistoryTabState } from "@root/generated/contract/presenter/restricted/customers/detail/CustomerHistoryTabScope"
import type { CustomerDeleteState } from "@root/generated/contract/presenter/restricted/customers/detail/delete/CustomerDeleteScope"
import {
  type CustomerListEvents,
  CustomerListScreen,
  SEARCH_DELAY,
  gridSortOf,
  sortTextOf,
} from "@root/views/restricted/customers/CustomerListView"
import { type CustomerFormEvents, CustomerFormScreen } from "@root/views/restricted/customers/CustomerFormView"
import { type CustomerNewEvents, CustomerNewScreen } from "@root/views/restricted/customers/CustomerNewView"
import { type CustomerDetailEvents, CustomerDetailScreen } from "@root/views/restricted/customers/CustomerDetailView"
import { type CustomerPetsTabEvents, CustomerPetsTabScreen } from "@root/views/restricted/customers/CustomerPetsTabView"
import {
  type CustomerHistoryTabEvents,
  CustomerHistoryTabScreen,
  describe as describeEvent,
} from "@root/views/restricted/customers/CustomerHistoryTabView"
import { type CustomerDeleteEvents, CustomerDeleteScreen } from "@root/views/restricted/customers/CustomerDeleteView"
import { segmentOf } from "@root/i18n"
import { formatMoney, formatNumber } from "@root/format"
import { t } from "@root/i18n"
import { button, childViews, click, draw, field, recorder, type } from "./support"
import GlobalSel from "@root/global-sel"
import CustomersSel from "@root/views/restricted/customers/customers-sel"
import PetsSel from "@root/views/restricted/pets/pets-sel"
import { CustomerSituation } from "@root/generated/contract/br/com/wdc/petshop/api/customer/CustomerSituation"
import { VisitStatus } from "@root/generated/contract/br/com/wdc/petshop/api/visit/VisitStatus"
import { PaymentMethod } from "@root/generated/contract/br/com/wdc/petshop/api/sale/PaymentMethod"
import { SaleStatus } from "@root/generated/contract/br/com/wdc/petshop/api/sale/SaleStatus"
import { CustomerDetailTab } from "@root/generated/contract/presenter/restricted/customers/detail/CustomerDetailTab"
import { HistoryKind } from "@root/generated/contract/presenter/restricted/customers/detail/HistoryKind"

const ANA = {
  id: 7,
  name: "Ana Souza",
  cpf: "52998224725",
  phone: "11912345678",
  email: "ana@petmail.example",
  unitName: "Campinas",
  petCount: 2,
  situation: CustomerSituation.DEBTOR,
  balance: -12050,
  createdAt: "2024-02-03T10:15",
}

describe("the codes' words", () => {
  test("a code becomes a key's segment by the pet shop's rule", () => {
    expect(["ACTIVE", "IN_PROGRESS", "ON_ACCOUNT", "PICKED_UP"].map(segmentOf)).toEqual([
      "active",
      "inProgress",
      "onAccount",
      "pickedUp",
    ])
  })

  test("the order's terms go to the grid and back", () => {
    expect(gridSortOf(["balance:desc", "name:asc"])).toEqual([
      { field: "balance", desc: true },
      { field: "name", desc: false },
    ])
    expect(sortTextOf([{ field: "petCount", desc: true }])).toBe("petCount:desc")
  })
})

describe("the customers' list", () => {
  beforeEach(() => vi.useFakeTimers())
  afterEach(() => vi.useRealTimers())

  const LIST: CustomerListState = {
    search: "",
    page: 1,
    pageSize: 25,
    sort: [],
    rows: [ANA],
    total: 1204,
    loading: false,
    canCreate: true,
    situationCounts: [
      { situation: "ACTIVE", count: 1000 },
      { situation: "INACTIVE", count: 104 },
      { situation: "DEBTOR", count: 100 },
    ],
    units: [{ id: 2, name: "Campinas", count: 300 }],
  }

  test("draws each row in the language's way, and counts the customers", () => {
    const { send } = recorder<CustomerListEvents>()
    const host = draw(() => <CustomerListScreen scope={LIST} send={send} />)
    const cells = [...host.querySelectorAll(`[role=row]:not(.${GlobalSel.gridHead}) [role=cell]`)].map((cell) => cell.textContent)
    expect(cells).toEqual([
      "Ana Souza",
      "529.982.247-25",
      "(11) 91234-5678",
      "ana@petmail.example",
      "Campinas",
      "2",
      t("customers.situations.debtor"),
      formatMoney(-12050),
    ])
    expect(host.textContent).toContain(t("customers.list.count", { count: "1204", total: formatNumber(1204) }))
  })

  test("searches once the typing stops, or at once on Enter", () => {
    const { send, sent } = recorder<CustomerListEvents>()
    const host = draw(() => <CustomerListScreen scope={LIST} send={send} />)
    const search = host.querySelector("input[type=search]") as HTMLInputElement
    type(search, "sil")
    type(search, "silva")
    vi.advanceTimersByTime(SEARCH_DELAY - 1)
    expect(sent).toEqual([])
    vi.advanceTimersByTime(1)
    expect(sent).toEqual([{ event: "onSearch", args: ["silva"] }])

    type(search, "souza")
    search.dispatchEvent(new KeyboardEvent("keydown", { key: "Enter", bubbles: true }))
    flush()
    vi.advanceTimersByTime(SEARCH_DELAY)
    expect(sent.slice(1)).toEqual([{ event: "onSearch", args: ["souza"] }])
  })

  test("sorts by a header, opens a row, and registers a new customer", () => {
    const { send, sent } = recorder<CustomerListEvents>()
    const host = draw(() => <CustomerListScreen scope={{ ...LIST, sort: ["name:asc"] }} send={send} />)
    click(host.querySelector(`.${GlobalSel.gridSort}`))
    click(host.querySelector(`.${GlobalSel.gridRowClick}`))
    click(button(host, t("customers.list.new")))
    expect(sent).toEqual([
      { event: "onSort", args: ["name:desc"] },
      { event: "onOpen", args: [7] },
      { event: "onNew", args: [] },
    ])
  })

  test("follows a new page reconciled into the same store, as the bridge applies it", () => {
    const { send } = recorder<CustomerListEvents>()
    const BIA = { ...ANA, id: 9, name: "Bia Lima", balance: -500 }
    const [scope, setScope] = createStore<CustomerListState>(structuredClone({ ...LIST, rows: [ANA, BIA] }))
    const host = draw(() => <CustomerListScreen scope={scope} send={send} />)
    const names = () => [...host.querySelectorAll(`.${GlobalSel.gridRowClick} [role=cell]:first-child`)].map((cell) => cell.textContent)
    expect(names()).toEqual(["Ana Souza", "Bia Lima"])
    setScope(reconcile(structuredClone({ ...LIST, rows: [ANA, BIA], sort: ["balance:desc"], loading: true })))
    flush()
    setScope(reconcile(structuredClone({ ...LIST, rows: [BIA, ANA], sort: ["balance:desc"], loading: false })))
    flush()
    expect(names()).toEqual(["Bia Lima", "Ana Souza"])
    setScope(reconcile(structuredClone({ ...LIST, rows: [{ ...BIA, name: "Bia Lima Neto" }] })))
    flush()
    expect(names()).toEqual(["Bia Lima Neto"])
  })

  test("pages, and clears the filters only when one is on", () => {
    const { send, sent } = recorder<CustomerListEvents>()
    const host = draw(() => <CustomerListScreen scope={{ ...LIST, situation: "DEBTOR" }} send={send} />)
    click(host.querySelector(`[aria-label="${t("components.ui.nextPage")}"]`))
    click(button(host, t("customers.list.clearFilters")))
    expect(sent).toEqual([
      { event: "onPage", args: [2] },
      { event: "onClearFilters", args: [] },
    ])

    const plain = draw(() => <CustomerListScreen scope={{ ...LIST, canCreate: false }} send={send} />)
    expect(button(plain, t("customers.list.clearFilters")).disabled).toBe(true)
    expect(plain.textContent).not.toContain(t("customers.list.new"))
  })

  test("a failure shows with a way to try again", () => {
    const { send, sent } = recorder<CustomerListEvents>()
    const scope: CustomerListState = {
      ...LIST,
      rows: [],
      error: { code: 1, message: { key: "customers.list.loadFailed", args: { reason: "" } } },
    }
    const host = draw(() => <CustomerListScreen scope={scope} send={send} />)
    expect(host.querySelector(`.${GlobalSel.gridError}`)?.textContent).toContain(t("customers.list.loadFailed", { reason: "" }).trim())
    click(button(host, t("components.ui.retry")))
    expect(sent).toEqual([{ event: "onRetry", args: [] }])
  })
})

describe("the customer form", () => {
  const FORM: CustomerFormState = {
    name: "Ana Souza",
    cpf: "52998224725",
    phone: "11912345678",
    phone2: "",
    email: "",
    marketing: true,
    unitId: 1,
    units: [{ id: 1, name: "São Paulo", state: "SP" }],
    addressViewId: "addr",
    referrerViewId: "ref",
    readOnly: false,
    dirty: false,
  }

  test("shows the customer with their punctuation, and draws the address and the referral", () => {
    const { send } = recorder<CustomerFormEvents>()
    const children = childViews()
    const host = draw(() => <CustomerFormScreen scope={FORM} send={send} draw={children.draw} />)
    expect(field(host, t("customers.form.fullName")).value).toBe("Ana Souza")
    expect(field(host, t("customers.form.cpf")).value).toBe("529.982.247-25")
    expect(field(host, t("customers.form.phone")).value).toBe("(11) 91234-5678")
    expect(children.drawn.map((child) => child.vsid)).toEqual(["addr", "ref"])
    expect(button(host, t("common.save")).disabled).toBe(true)
  })

  test("sends what is typed, saves once changed, and gives up", () => {
    const { send, sent } = recorder<CustomerFormEvents>()
    const host = draw(() => <CustomerFormScreen scope={{ ...FORM, dirty: true }} send={send} draw={childViews().draw} />)
    type(field(host, t("customers.form.fullName")), "Ana Souza Lima")
    type(field(host, t("customers.form.phone2")), "1133334444")
    click(button(host, t("common.save")))
    click(button(host, t("common.cancel")))
    expect(sent).toEqual([
      { event: "onSyncName", args: ["Ana Souza Lima"] },
      { event: "onSyncPhone2", args: ["1133334444"] },
      { event: "onSave", args: [] },
      { event: "onCancel", args: [] },
    ])
  })

  test("marks what is wrong, says why a save was refused, and read only offers no save", () => {
    const { send } = recorder<CustomerFormEvents>()
    const scope: CustomerFormState = {
      ...FORM,
      cpfError: { key: "customers.form.cpfInvalid" },
      error: { code: 1, message: { key: "apiError.customer.cpfTaken" } },
    }
    const host = draw(() => <CustomerFormScreen scope={scope} send={send} draw={childViews().draw} />)
    expect(host.textContent).toContain(t("customers.form.cpfInvalid"))
    expect(host.querySelector(`.${GlobalSel.formError}`)?.textContent).toBe(t("apiError.customer.cpfTaken"))

    const shown = draw(() => <CustomerFormScreen scope={{ ...FORM, readOnly: true }} send={send} draw={childViews().draw} />)
    expect(shown.textContent).not.toContain(t("common.save"))
    expect(field(shown, t("customers.form.fullName")).readOnly).toBe(true)
  })
})

describe("the registration's dialog", () => {
  test("draws the form, and closes", () => {
    const { send, sent } = recorder<CustomerNewEvents>()
    const children = childViews()
    draw(() => <CustomerNewScreen scope={{ formViewId: "form" }} send={send} draw={children.draw} />)
    const dialog = document.querySelector("[role=dialog]") as HTMLElement
    expect(dialog.textContent).toContain(t("customers.list.new"))
    expect(children.drawn.map((child) => child.vsid)).toEqual(["form"])
    click(dialog.querySelector(`[aria-label="${t("common.close")}"]`))
    expect(sent).toEqual([{ event: "onClose", args: [] }])
  })
})

describe("the record", () => {
  const RECORD: CustomerDetailState = {
    customer: 7,
    card: { ...ANA, marketing: true },
    tab: CustomerDetailTab.DATA,
    tabBodyViewId: "tab",
    canDelete: true,
  }

  test("heads with the customer, their situation and debt, and draws the tab on show", () => {
    const { send } = recorder<CustomerDetailEvents>()
    const children = childViews()
    const host = draw(() => <CustomerDetailScreen scope={RECORD} send={send} draw={children.draw} />)
    expect(host.querySelector(`.${CustomersSel.avatar}`)?.textContent).toBe("AS")
    expect(host.querySelector("h1")?.textContent).toBe("Ana Souza")
    expect(host.textContent).toContain(t("customers.situations.debtor"))
    expect(host.textContent).toContain(t("customers.detail.acceptsOffers"))
    expect(host.textContent).toContain(t("customers.detail.balance", { amount: formatMoney(-12050) }))
    expect(host.querySelector(`.${GlobalSel.pageSubtitle}`)?.textContent).toContain("529.982.247-25")
    expect(children.drawn.map((child) => child.vsid)).toEqual(["tab"])
  })

  test("switches tabs, goes back, and asks for the deletion", () => {
    const { send, sent } = recorder<CustomerDetailEvents>()
    const host = draw(() => <CustomerDetailScreen scope={RECORD} send={send} draw={childViews().draw} />)
    const pets = [...host.querySelectorAll("[role=tab]")].find((tab) => tab.textContent === t("customers.detail.tabs.pets"))
    pets?.dispatchEvent(new MouseEvent("mousedown", { bubbles: true, button: 0 }))
    pets?.dispatchEvent(new PointerEvent("pointerdown", { bubbles: true, button: 0, pointerType: "mouse" }))
    flush()
    click(button(host, t("customers.detail.back")))
    click(button(host, t("customers.detail.delete")))
    expect(sent).toEqual([
      { event: "onSelectTab", args: [CustomerDetailTab.PETS] },
      { event: "onBack", args: [] },
      { event: "onDelete", args: [] },
    ])
  })

  test("a customer that does not exist says so, with no tabs and no deletion", () => {
    const { send } = recorder<CustomerDetailEvents>()
    const scope: CustomerDetailState = {
      customer: undefined,
      canDelete: true,
      error: { code: 1, message: { key: "customers.detail.missing" } },
    }
    const host = draw(() => <CustomerDetailScreen scope={scope} send={send} draw={childViews().draw} />)
    expect(host.querySelector("[role=alert]")?.textContent).toContain(t("customers.detail.missing"))
    expect(host.querySelector("[role=tablist]")).toBeNull()
    expect(host.textContent).not.toContain(t("customers.detail.delete"))
  })
})

describe("the record's tabs", () => {
  test("the pets come as cards, each opening its record; a new one is registered", () => {
    const { send, sent } = recorder<CustomerPetsTabEvents>()
    const scope: CustomerPetsTabState = {
      canCreate: true,
      pets: [
        { id: 1, name: "Rex", speciesId: "dog", speciesName: "Dog", breedName: "", sex: "M", size: "L", neutered: true },
        { id: 2, name: "Mia", speciesId: "cat", speciesName: "Cat", breedName: "Siamese", sex: "F", size: "S", birth: null as never },
      ],
    }
    const host = draw(() => <CustomerPetsTabScreen scope={scope} send={send} />)
    const cards = [...host.querySelectorAll(`.${PetsSel.petsCard}`)].map((card) =>
      [...card.querySelectorAll("span")].map((part) => part.textContent),
    )
    expect(cards).toEqual([
      ["Rex", `Dog · ${t("pets.srd")}`, `${t("pets.sexes.m")} · ${t("pets.ageUnknown")}`],
      ["Mia", "Cat · Siamese", `${t("pets.sexes.f")} · ${t("pets.ageUnknown")}`],
    ])
    expect(host.textContent).toContain(t("customers.petsTab.count", { count: "2" }))
    click(host.querySelectorAll(`.${PetsSel.petsCard}`)[1])
    click(button(host, t("customers.petsTab.newPet")))
    expect(sent).toEqual([
      { event: "onOpen", args: [2] },
      { event: "onNew", args: [] },
    ])
  })

  test("the history words each visit and purchase, and sums what was spent", () => {
    const { send } = recorder<CustomerHistoryTabEvents>()
    const scope: CustomerHistoryTabState = {
      events: [
        {
          key: "a1",
          at: "2026-01-10T09:30",
          kind: HistoryKind.VISIT,
          petName: "Rex",
          serviceNames: ["Bath", "Grooming"],
          professionalName: "Davi",
          itemCount: 0,
          methods: [],
          visitStatus: VisitStatus.PICKED_UP,
          amount: 9000,
        },
        {
          key: "v2",
          at: "2026-01-08T16:00",
          kind: HistoryKind.SALE,
          petName: "",
          serviceNames: [],
          professionalName: "",
          itemCount: 3,
          methods: [PaymentMethod.PIX, PaymentMethod.ON_ACCOUNT],
          saleStatus: SaleStatus.PAID,
          amount: 15990,
        },
      ],
      spent: 15990,
      visitCount: 1,
      lastVisit: "2026-01-10T09:30",
    }
    const host = draw(() => <CustomerHistoryTabScreen scope={scope} send={send} />)
    expect(describeEvent(scope.events![0]!)).toBe("Rex: Bath, Grooming (Davi)")
    expect(describeEvent(scope.events![1]!)).toBe(
      `${t("customers.history.items", { count: "3" })} · ${t("customers.history.methods.pix")}, ${t("customers.history.methods.onAccount")}`,
    )
    const rows = [...host.querySelectorAll(`[role=row]:not(.${GlobalSel.gridHead})`)].map((row) =>
      [...row.querySelectorAll("[role=cell]")].map((cell) => cell.textContent),
    )
    expect(rows[0]?.[3]).toBe(t("customers.history.visitStatus.pickedUp"))
    expect(rows[1]?.[3]).toBe(t("customers.history.saleStatus.paid"))
    expect(host.querySelector(`.${GlobalSel.kpi} strong`)?.textContent).toBe(formatMoney(15990))
  })
})

describe("the deletion's dialog", () => {
  test("asks, naming the customer, and confirms or closes", () => {
    const { send, sent } = recorder<CustomerDeleteEvents>()
    const scope: CustomerDeleteState = {
      allowed: true,
      question: { key: "customers.delete.question", args: { who: "Ana Souza", pets: "2" } },
    }
    draw(() => <CustomerDeleteScreen scope={scope} send={send} />)
    const dialog = document.querySelector("[role=alertdialog]") as HTMLElement
    expect(dialog.textContent).toContain("Ana Souza")
    click(button(dialog, t("customers.delete.confirm")))
    click(button(dialog, t("common.cancel")))
    expect(sent).toEqual([
      { event: "onConfirm", args: [] },
      { event: "onClose", args: [] },
    ])
  })

  test("a refusal stays in it", () => {
    const { send } = recorder<CustomerDeleteEvents>()
    const refused: CustomerDeleteState = {
      allowed: true,
      question: { key: "customers.delete.question", args: { who: "Ana", pets: "0" } },
      error: { code: 1, message: { key: "apiError.customer.customerInUse" } },
    }
    draw(() => <CustomerDeleteScreen scope={refused} send={send} />)
    expect(document.querySelector("[role=alertdialog] [role=alert]")?.textContent).toBe(
      t("apiError.customer.customerInUse"),
    )
  })

  test("a profile that may not is told so", () => {
    const { send } = recorder<CustomerDeleteEvents>()
    draw(() => <CustomerDeleteScreen scope={{ allowed: false }} send={send} />)
    const dialog = document.querySelector("[role=alertdialog]") as HTMLElement
    expect(dialog.textContent).toContain(t("customers.delete.notAllowed"))
    expect(button(dialog, t("customers.delete.confirm")).disabled).toBe(true)
  })
})

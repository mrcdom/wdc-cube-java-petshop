import { flush } from "solid-js"
import { afterEach, beforeEach, describe, expect, test, vi } from "vitest"
import type { ServicesState } from "@root/generated/contract/presenter/restricted/services/ServicesScope"
import type { ServiceNewState } from "@root/generated/contract/presenter/restricted/services/newservice/ServiceNewScope"
import type { StockState } from "@root/generated/contract/presenter/restricted/stock/StockScope"
import type { StockMovementState } from "@root/generated/contract/presenter/restricted/stock/movement/StockMovementScope"
import type { StockCountState } from "@root/generated/contract/presenter/restricted/stock/count/StockCountScope"
import { type ServicesEvents, ServicesScreen, adjustValid } from "@root/views/restricted/services/ServicesView"
import { type ServiceNewEvents, ServiceNewScreen } from "@root/views/restricted/services/ServiceNewView"
import { formatMinutes } from "@root/views/restricted/services/labels"
import { type StockEvents, SEARCH_DELAY, StockScreen, entriesOf } from "@root/views/restricted/stock/StockView"
import { type StockMovementEvents, StockMovementScreen } from "@root/views/restricted/stock/StockMovementView"
import { type StockCountEvents, StockCountScreen } from "@root/views/restricted/stock/StockCountView"
import { formatMoney } from "@root/format"
import { t } from "@root/i18n"
import { button, childViews, click, draw, field, recorder, scoped, type } from "./support"
import GlobalSel from "@root/global-sel"
import StockSel from "@root/views/restricted/stock/stock-sel"
import { StockGrouping } from "@root/generated/contract/br/com/wdc/petshop/api/stock/StockGrouping"
import { StockSort } from "@root/generated/contract/br/com/wdc/petshop/api/stock/StockSort"

describe("the services' price table", () => {
  const TABLE: ServicesState = {
    tabs: [
      { count: 2 },
      { category: "BATH", color: "#4f9bd9", count: 2 },
    ],
    category: "BATH",
    sizes: ["S", "M", "L", "XL"],
    rows: [
      { id: 1, name: "Banho", category: "BATH", color: "#4f9bd9", minutes: 90, prices: [5000, 6000, 7000, 8000], changed: ["S"] },
      { id: 2, name: "Banho curto", category: "BATH", color: "#4f9bd9", minutes: 45, prices: [3000, 3500, 4000, 4500], changed: [] },
    ],
    pendingCount: 1,
    pendingServices: 1,
    adjust: "5",
  }

  test("words the durations and the adjustments it takes", () => {
    expect(formatMinutes(45)).toBe(t("services.minutes", { minutes: "45" }))
    expect(formatMinutes(120)).toBe(t("services.hours", { hours: "2" }))
    expect(formatMinutes(90)).toBe(t("services.hoursMinutes", { hours: "1", minutes: "30" }))
    expect(adjustValid("5")).toBe(true)
    expect(adjustValid("-50")).toBe(true)
    expect(adjustValid("2,5")).toBe(true)
    expect(adjustValid("0")).toBe(false)
    expect(adjustValid("101")).toBe(false)
    expect(adjustValid("")).toBe(false)
  })

  test("marks the pending cells, edits one on a double-click, and saves", () => {
    const { send, sent } = recorder<ServicesEvents>()
    const host = draw(() => <ServicesScreen scope={TABLE} send={send} />)
    expect(host.textContent).toContain(formatMoney(5000))
    expect(host.textContent).toContain(t("services.category.bath"))
    expect(host.querySelectorAll(`.${GlobalSel.editCellChanged}`)).toHaveLength(1)
    const cell = host.querySelector(`[aria-label^="${t("services.cellOf", { label: t("services.sizePrices.m"), name: "Banho" })}"]`)
    cell!.dispatchEvent(new MouseEvent("dblclick", { bubbles: true }))
    flush()
    const input = host.querySelector(`.${GlobalSel.editCellInput}`) as HTMLInputElement
    expect(input).not.toBeNull()
    type(input, "65")
    input.dispatchEvent(new KeyboardEvent("keydown", { key: "Enter", bubbles: true }))
    click(button(host, t("services.save")))
    expect(sent).toEqual([
      { event: "onEditCell", args: [1, "M", "65.00"] },
      { event: "onSave", args: [] },
    ])
  })

  test("adjusts the tab on show, and the new service opens a dialog", () => {
    const { scope, send, sent } = scoped<ServicesState, ServicesEvents>({ ...TABLE, pendingCount: 0, pendingServices: 0 })
    const host = draw(() => <ServicesScreen scope={scope} send={send} />)
    expect(button(host, t("services.save")).disabled).toBe(true)
    type(field(host, t("services.adjust")), "200")
    expect(button(host, t("services.adjustApply")).disabled).toBe(true)
    type(field(host, t("services.adjust")), "10")
    click(button(host, t("services.adjustApply")))
    click(button(host, t("services.newService")))
    expect(sent).toEqual([
      { event: "adjust", args: ["200"] },
      { event: "adjust", args: ["10"] },
      { event: "onAdjust", args: [] },
      { event: "onNew", args: [] },
    ])
  })

  test("the new service's dialog sends what is typed, and shows what is wrong", () => {
    const { send, sent } = recorder<ServiceNewEvents>()
    const state: ServiceNewState = {
      name: "",
      minutes: "60",
      sizes: ["S", "M", "L", "XL"],
      prices: ["", "", "", ""],
      categories: [{ id: "BATH", color: "#4f9bd9" }],
      priceErrors: ["S"],
    }
    draw(() => <ServiceNewScreen scope={state} send={send} />)
    const dialog = document.querySelector("[role=dialog]") as HTMLElement
    expect(dialog.textContent).toContain(t("services.form.priceRequired"))
    type(field(dialog, t("services.form.name")), "Banho de ofurô")
    type(field(dialog, t("services.form.price", { size: t("services.sizes.s") })), "80,00")
    click(button(dialog, t("services.save")))
    expect(sent).toEqual([
      { event: "name", args: ["Banho de ofurô"] },
      { event: "onSyncPrice", args: ["S", "80,00"] },
      { event: "onSave", args: [] },
    ])
  })
})

describe("the stock", () => {
  beforeEach(() => vi.useFakeTimers())
  afterEach(() => vi.useRealTimers())

  const STOCK: StockState = {
    unitName: "Paulista",
    productCount: 5000,
    totalValue: 123456,
    alertCount: 40,
    zeroCount: 7,
    group: StockGrouping.CATEGORY,
    alerts: false,
    search: "",
    page: 1,
    pageSize: 50,
    sort: [{ field: StockSort.PRODUCT_NAME, descending: false }],
    rows: [
      { productId: 1, sku: "A-1", productName: "Osso", categoryName: "Brinquedos", supplierName: "Pet", quantity: 3, minimum: 5, shortage: 2, status: "LOW", cost: 500, value: 1500, batch: "", group: "Brinquedos" },
      { productId: 2, sku: "A-2", productName: "Ração", categoryName: "Rações", supplierName: "Pet", quantity: 0, minimum: 2, shortage: 2, status: "OUT_OF_STOCK", cost: 900, value: 0, batch: "L1", expires: "2027-03-01", group: "Rações" },
    ],
    groups: [
      { name: "Brinquedos", count: 12, quantity: 80, shortage: 2, value: 40000 },
      { name: "Rações", count: 3, quantity: 10, shortage: 2, value: 9000 },
    ],
    total: 15,
    sumQuantity: 90,
    sumShortage: 4,
    sumValue: 49000,
  }

  test("heads each group with its sums, and ends the page with the list's", () => {
    expect(entriesOf(STOCK).map((entry) => entry.key)).toEqual(["g:Brinquedos", "p:1", "g:Rações", "p:2", "totals"])
    const host = draw(() => <StockScreen scope={STOCK} send={recorder<StockEvents>().send} />)
    expect(host.querySelectorAll(`.${StockSel.group}`)).toHaveLength(2)
    expect(host.querySelector(`.${StockSel.group}`)!.textContent).toContain(formatMoney(40000))
    expect(host.querySelector(`.${StockSel.totals}`)!.textContent).toContain(formatMoney(49000))
    expect(host.textContent).toContain(t("products.stockStatus.outOfStock"))
    expect(host.textContent).toContain(t("stock.unit", { name: "Paulista" }))
  })

  test("searches once the typing rests, sorts, filters the alerts and opens the dialogs", () => {
    const { send, sent } = recorder<StockEvents>()
    const host = draw(() => <StockScreen scope={STOCK} send={send} />)
    type(host.querySelector("input[type=search]") as HTMLInputElement, "osso")
    expect(sent).toEqual([])
    vi.advanceTimersByTime(SEARCH_DELAY)
    click(button(host, `${t("stock.col.value")}↕`))
    click(host.querySelector(`.${GlobalSel.checkboxInput}`))
    click(button(host, t("stock.count")))
    click(button(host, t("stock.newMovement")))
    expect(sent).toEqual([
      { event: "onSearch", args: ["osso"] },
      { event: "onSort", args: [[{ field: StockSort.VALUE, descending: false }]] },
      { event: "onAlerts", args: [1] },
      { event: "onCount", args: [] },
      { event: "onNewMovement", args: [] },
    ])
  })

  test("a column of two lines orders by either", () => {
    const { send, sent } = recorder<StockEvents>()
    const host = draw(() => <StockScreen scope={{ ...STOCK, sort: [{ field: StockSort.SKU, descending: false }] }} send={send} />)
    expect(host.querySelector("[role=columnheader]")!.getAttribute("aria-sort")).toBe("ascending")
    click(button(host, `${t("stock.col.sku")}↑`))
    click(button(host, `${t("stock.col.product")}↕`))
    expect(sent).toEqual([
      { event: "onSort", args: [[{ field: StockSort.SKU, descending: true }]] },
      { event: "onSort", args: [[{ field: StockSort.PRODUCT_NAME, descending: false }]] },
    ])
  })

  test("the movement's dialog draws the picker without a product", () => {
    const { draw: stand, drawn } = childViews()
    const { send } = recorder<StockMovementEvents>()
    draw(() => <StockMovementScreen scope={{ pickerViewId: "picker-9", kinds: ["IN", "OUT", "ADJUSTMENT"], kind: "IN" }} send={send} draw={stand} />)
    expect(drawn.map((each) => each.vsid)).toEqual(["picker-9"])
  })

  test("the movement's dialog draws the stock's change with a product", () => {
    const { draw: stand } = childViews()
    const { send, sent } = recorder<StockMovementEvents>()
    const state: StockMovementState = {
      pickerViewId: "picker-9",
      product: 1,
      productName: "Osso",
      sku: "A-1",
      unitName: "Paulista",
      current: 3,
      minimum: 5,
      kinds: ["IN", "OUT", "ADJUSTMENT"],
      kind: "OUT",
      quantity: "2",
      after: 1,
      canSave: true,
      recent: [{ id: 7, at: "2026-12-27T10:15", kind: "OUT", quantity: -2 }],
    }
    draw(() => <StockMovementScreen scope={state} send={send} draw={stand} />)
    const dialog = document.querySelector("[role=dialog]") as HTMLElement
    expect(dialog.textContent).toContain("Osso")
    expect(dialog.textContent).toContain("3 → 1")
    expect(dialog.textContent).toContain("-2")
    type(field(dialog, t("stock.movement.quantityCaption")), "3")
    click(button(dialog, t("stock.movement.save")))
    expect(sent).toEqual([
      { event: "quantity", args: ["3"] },
      { event: "onSave", args: [] },
    ])
  })

  test("the count's dialog sends each count, and sums up the discrepancies", () => {
    const { send, sent } = recorder<StockCountEvents>()
    const state: StockCountState = {
      categories: [{ id: 9, path: "Cães › Brinquedos", count: 2 }],
      category: 9,
      rows: [
        { productId: 1, sku: "A-1", productName: "Osso", categoryName: "Brinquedos", expected: 3, counted: 5, diff: 2 },
        { productId: 2, sku: "A-2", productName: "Bola", categoryName: "Brinquedos", expected: 4 },
      ],
      page: 1,
      pageSize: 2,
      total: 3,
      countedCount: 1,
      divergentCount: 1,
      balance: 2,
      canApply: true,
    }
    draw(() => <StockCountScreen scope={state} send={send} />)
    const dialog = document.querySelector("[role=dialog]") as HTMLElement
    expect(dialog.textContent).toContain(t("stock.counting.balance", { value: "+2" }))
    expect(dialog.textContent).toContain(t("stock.counting.counted", { counted: "1", total: "3" }))
    const input = dialog.querySelector(`[aria-label="${t("stock.counting.countedOf", { name: "Bola" })}"]`) as HTMLInputElement
    input.value = "4"
    input.dispatchEvent(new Event("change", { bubbles: true }))
    input.value = "x"
    input.dispatchEvent(new Event("change", { bubbles: true }))
    click(button(dialog, t("stock.counting.apply")))
    expect(dialog.textContent).toContain(t("components.ui.pageOf", { page: "1", pages: "2" }))
    click(dialog.querySelector(`button[aria-label="${t("components.ui.nextPage")}"]`))
    expect(sent).toEqual([
      { event: "onCount", args: [2, "4"] },
      { event: "onApply", args: [] },
      { event: "onPage", args: [2] },
    ])
  })
})

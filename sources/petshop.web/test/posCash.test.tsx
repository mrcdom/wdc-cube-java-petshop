import { afterEach, beforeEach, describe, expect, test, vi } from "vitest"
import type { PosState } from "@root/generated/contract/presenter/restricted/pos/PosScope"
import type { PosPaymentState } from "@root/generated/contract/presenter/restricted/pos/payment/PosPaymentScope"
import type { PosReceiptState } from "@root/generated/contract/presenter/restricted/pos/receipt/PosReceiptScope"
import type { CashState } from "@root/generated/contract/presenter/restricted/cash/CashScope"
import type { CashWithdrawalState } from "@root/generated/contract/presenter/restricted/cash/withdrawal/CashWithdrawalScope"
import type { CashClosingState } from "@root/generated/contract/presenter/restricted/cash/closing/CashClosingScope"
import { type PosEvents, PosScreen, SEARCH_DELAY } from "@root/views/restricted/pos/PosView"
import { type PosPaymentEvents, PosPaymentScreen, authStatus } from "@root/views/restricted/pos/PosPaymentView"
import { type PosReceiptEvents, PosReceiptScreen } from "@root/views/restricted/pos/PosReceiptView"
import { centsOf } from "@root/views/restricted/pos/money"
import { type CashEvents, CashScreen } from "@root/views/restricted/cash/CashView"
import { type CashWithdrawalEvents, CashWithdrawalScreen } from "@root/views/restricted/cash/CashWithdrawalView"
import { type CashClosingEvents, CashClosingScreen } from "@root/views/restricted/cash/CashClosingView"
import { differenceLabel } from "@root/views/restricted/cash/labels"
import { formatMoney } from "@root/format"
import { t } from "@root/i18n"
import { button, childViews, click, draw, field, recorder, scoped, type } from "./support"
import GlobalSel from "@root/global-sel"
import CashSel from "@root/views/restricted/cash/cash-sel"
import PosSel from "@root/views/restricted/pos/pos-sel"

describe("the amounts typed", () => {
  test("in reais, with a mask or by hand", () => {
    expect(centsOf("1234.56")).toBe(123456)
    expect(centsOf("1.234,56")).toBe(123456)
    expect(centsOf("R$ 12,5")).toBe(1250)
    expect(centsOf("")).toBeUndefined()
    expect(centsOf("abc")).toBeUndefined()
  })
})

describe("the point of sale", () => {
  beforeEach(() => vi.useFakeTimers())
  afterEach(() => vi.useRealTimers())

  const POS: PosState = {
    sale: 42,
    customerPickerViewId: "picker-1",
    searched: "osso",
    size: "M",
    results: [
      { key: "p1", kind: "PRODUCT", refId: 1, name: "Osso", sku: "FF-1", category: "Toys", price: 1500, stock: 4, available: true },
      { key: "p2", kind: "PRODUCT", refId: 2, name: "Osso grande", sku: "FF-2", category: "Toys", price: 2500, stock: 0, available: false },
      { key: "s3", kind: "SERVICE", refId: 3, name: "Banho", minutes: 60, price: 6000, available: true },
    ],
    shortcuts: [{ refId: 3, name: "Banho", category: "BATH", color: "#4f9bd9", price: 6000 }],
    lines: [{ key: "0", kind: "PRODUCT", refId: 1, name: "Osso", quantity: 2, price: 1500, discount: 200, subtotal: 2800 }],
    total: 2800,
    canCheckout: true,
  }

  test("searches once the typing rests, adds the first on Enter, and draws the customer picker", () => {
    const { send, sent } = recorder<PosEvents>()
    const { draw: stand, drawn } = childViews()
    const host = draw(() => <PosScreen scope={POS} send={send} draw={stand} />)
    expect(drawn.map((each) => each.vsid)).toEqual(["picker-1"])
    const search = host.querySelector("input[type=search]") as HTMLInputElement
    expect(search.value).toBe("osso")
    type(search, "osso g")
    expect(sent).toEqual([])
    vi.advanceTimersByTime(SEARCH_DELAY)
    expect(sent).toEqual([{ event: "onSearch", args: ["osso g"] }])
    search.dispatchEvent(new KeyboardEvent("keydown", { key: "Enter", bubbles: true }))
    expect(sent.at(-1)).toEqual({ event: "onAddFirst", args: ["osso g"] })
    expect(host.textContent).toContain("FF-1 · Toys")
    expect(host.textContent).toContain(t("pos.serviceDetail", { minutes: "60", size: "M" }))
    expect(host.textContent).toContain(t("pos.noStock"))
  })

  test("words the cart's totals, edits a line's discount in reais, and sends the steps", () => {
    const { send, sent } = recorder<PosEvents>()
    const host = draw(() => <PosScreen scope={POS} send={send} draw={childViews().draw} />)
    expect(host.textContent).toContain(t("pos.items", { count: "2" }))
    expect(host.textContent).toContain(formatMoney(3000))
    expect(host.textContent).toContain(`− ${formatMoney(200)}`)
    const discount = host.querySelector(`input[aria-label="${t("pos.discountOf", { name: "Osso" })}"]`) as HTMLInputElement
    expect(discount.value).toBe("2")
    discount.value = "3,5"
    discount.dispatchEvent(new Event("change", { bubbles: true }))
    click(host.querySelector(`.${PosSel.shortcut}`))
    click(button(host, t("pos.checkout")))
    click(button(host, t("pos.discard")))
    expect(sent).toEqual([
      { event: "onEditLine", args: ["0", 2, 350] },
      { event: "onAddShortcut", args: [3] },
      { event: "onCheckout", args: [] },
      { event: "onDiscard", args: [] },
    ])
  })

  test("an empty cart has nothing to pay or discard", () => {
    const { send } = recorder<PosEvents>()
    const host = draw(() => <PosScreen scope={{ lines: [], total: 0, size: "M" }} send={send} draw={childViews().draw} />)
    expect(host.textContent).toContain(t("pos.newSale"))
    expect(host.textContent).toContain(t("pos.emptyCart"))
    expect(button(host, t("pos.checkout")).disabled).toBe(true)
    expect(button(host, t("pos.discard")).disabled).toBe(true)
  })
})

describe("the payment", () => {
  const PAYMENT: PosPaymentState = {
    sale: 42,
    method: "CASH",
    methods: ["CASH", "PIX", "DEBIT", "CREDIT", "ON_ACCOUNT"],
    total: 2800,
    itemCount: 2,
    customerName: "",
    maxInstallments: 2,
    received: "",
    canConfirm: false,
    blocker: { key: "pos.payment.informReceived", args: {} },
  }

  test("words the change as the cash is typed, and sends it", () => {
    const { scope, send, sent } = scoped<PosPaymentState, PosPaymentEvents>(PAYMENT)
    draw(() => <PosPaymentScreen scope={scope} send={send} />)
    const dialog = document.querySelector("[role=dialog]") as HTMLElement
    expect(dialog.textContent).toContain(t("pos.payment.informReceived"))
    type(field(dialog, t("pos.payment.received")), "50,00")
    expect(dialog.textContent).toContain(t("pos.payment.change", { amount: formatMoney(2200) }))
    type(field(dialog, t("pos.payment.received")), "10")
    expect(dialog.textContent).toContain(t("pos.payment.missing", { amount: formatMoney(1800) }))
    expect(sent.map((each) => each.event)).toEqual(["received", "received"])
  })

  test("while the issuer authorizes, its wait and how far it got", () => {
    const { send } = recorder<PosPaymentEvents>()
    draw(() => <PosPaymentScreen scope={{ ...PAYMENT, method: "CREDIT", authorizing: true, progress: 0.5 }} send={send} />)
    const dialog = document.querySelector("[role=dialog]") as HTMLElement
    expect(dialog.textContent).toContain(t("pos.payment.authCard", { amount: formatMoney(2800) }))
    expect(dialog.textContent).toContain(t("pos.payment.waiting"))
    expect(authStatus(0.1)).toBe(t("pos.payment.connecting"))
    expect(authStatus(0.9)).toBe(t("pos.payment.confirming"))
    expect(dialog.querySelector("progress")?.getAttribute("value")).toBe("0.5")
  })

  test("on credit, the installments", () => {
    const { send } = recorder<PosPaymentEvents>()
    draw(() => <PosPaymentScreen scope={{ ...PAYMENT, method: "CREDIT", canConfirm: true, blocker: undefined }} send={send} />)
    const dialog = document.querySelector("[role=dialog]") as HTMLElement
    expect(dialog.textContent).toContain(t("pos.payment.installments"))
    expect(button(dialog, t("pos.payment.confirm")).disabled).toBe(false)
  })

  test("the receipt, in a frame with no scripts", () => {
    const { send, sent } = recorder<PosReceiptEvents>()
    const state: PosReceiptState = { receiptSale: 42, html: "<!doctype html><h1>Patas &amp; Cia</h1>" }
    draw(() => <PosReceiptScreen scope={state} send={send} />)
    const frame = document.querySelector("iframe") as HTMLIFrameElement
    expect(frame.getAttribute("sandbox")).toBe("allow-modals allow-same-origin")
    click(button(document.body, t("pos.receipt.newSale")))
    expect(sent).toEqual([{ event: "onClose", args: [] }])
  })
})

describe("the cash register", () => {
  const TODAY = "2026-12-28"
  const CASH: CashState = {
    day: TODAY,
    today: TODAY,
    status: "OPEN",
    opening: 20000,
    cashSales: 5600,
    topUps: 5000,
    withdrawals: 3000,
    expected: 27600,
    saleCount: 3,
    methods: [
      { method: "CASH", amount: 5600 },
      { method: "PIX", amount: 1200 },
    ],
    movements: [{ key: "0", at: "2026-12-28T10:15", kind: "WITHDRAWAL", amount: -3000, note: "" }],
    history: [{ date: "2026-12-27", open: false, saleCount: 40, opening: 20000, expected: 90000, closing: 89750, difference: -250 }],
    canOperate: true,
    openingText: "200.00",
  }

  test("today's register open: its drawer, its methods, its movements, the history", () => {
    const { send, sent } = recorder<CashEvents>()
    const host = draw(() => <CashScreen scope={CASH} send={send} />)
    expect(host.textContent).toContain(t("cash.status.open"))
    expect(host.textContent).toContain(formatMoney(27600))
    expect(host.textContent).toContain(formatMoney(6800))
    expect(host.textContent).toContain(`− ${formatMoney(3000)}`)
    expect(host.textContent).toContain(differenceLabel(-250))
    expect(host.textContent).toContain(t("cash.sales", { count: "3" }))
    click(button(host, t("cash.movementButton")))
    click(button(host, t("cash.closeRegister")))
    click(host.querySelector(`.${CashSel.history} .${GlobalSel.gridRowClick}`))
    expect(sent).toEqual([
      { event: "onMovement", args: [] },
      { event: "onCloseRegister", args: [] },
      { event: "onSelectDate", args: ["2026-12-27"] },
    ])
  })

  test("with no register today, it is opened with the change typed", () => {
    const { send, sent } = recorder<CashEvents>()
    const host = draw(() => <CashScreen scope={{ ...CASH, status: "NO_REGISTER", methods: [], movements: [] }} send={send} />)
    expect(host.textContent).toContain(t("cash.status.notOpenToday"))
    expect(button(host, t("cash.movementButton")).disabled).toBe(true)
    type(field(host, t("cash.openingValue")), "150,00")
    click(button(host, t("cash.openRegister")))
    expect(sent).toEqual([
      { event: "openingText", args: ["150,00"] },
      { event: "onOpenRegister", args: [] },
    ])
  })

  test("a withdrawal over the drawer is marked, and what the drawer holds after one", () => {
    const { send, sent } = recorder<CashWithdrawalEvents>()
    const state: CashWithdrawalState = { kind: "WITHDRAWAL", drawer: 27600, after: 22600, canSave: true }
    draw(() => <CashWithdrawalScreen scope={state} send={send} />)
    const dialog = document.querySelector("[role=dialog]") as HTMLElement
    expect(dialog.textContent).toContain(t("cash.withdrawal.drawer", { amount: formatMoney(27600) }))
    expect(dialog.textContent).toContain(t("cash.withdrawal.after", { amount: formatMoney(22600) }))
    type(field(dialog, t("cash.withdrawal.amount")), "50,00")
    click(button(dialog, t("cash.withdrawal.save")))
    expect(sent).toEqual([
      { event: "amount", args: ["50,00"] },
      { event: "onSave", args: [] },
    ])
  })

  test("the closing counts bills and coins, and asks to acknowledge a discrepancy", () => {
    const { send, sent } = recorder<CashClosingEvents>()
    const state: CashClosingState = {
      step: 1,
      expected: 27600,
      denominations: [20000, 10000, 5],
      counts: [1, 0, 3],
      counted: 20015,
      difference: -7585,
      canConfirm: false,
    }
    draw(() => <CashClosingScreen scope={state} send={send} />)
    const dialog = document.querySelector("[role=dialog]") as HTMLElement
    expect(dialog.textContent).toContain(formatMoney(20015))
    const inputs = dialog.querySelectorAll(`.${CashSel.closingCount} input`)
    expect(inputs.length).toBe(3)
    type(inputs[1] as HTMLInputElement, "2")
    click(button(dialog, t("cash.closing.next")))
    expect(sent).toEqual([
      { event: "onCount", args: [1, "2"] },
      { event: "onGoStep", args: [2] },
    ])
  })

  test("at the discrepancy, its words and the acknowledgment", () => {
    const { send } = recorder<CashClosingEvents>()
    draw(() => <CashClosingScreen scope={{ step: 3, difference: -250, counts: [], denominations: [] }} send={send} />)
    const dialog = document.querySelector("[role=dialog]") as HTMLElement
    expect(dialog.textContent).toContain(t("cash.closing.missing", { amount: formatMoney(250) }))
    expect(dialog.textContent).toContain(t("cash.closing.acknowledge"))
  })
})

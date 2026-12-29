import { describe, expect, test } from "vitest"
import type { SupplierListState } from "@root/generated/contract/presenter/restricted/suppliers/list/SupplierListScope"
import type { SupplierDetailState } from "@root/generated/contract/presenter/restricted/suppliers/detail/SupplierDetailScope"
import type { SupplierOrderState } from "@root/generated/contract/presenter/restricted/suppliers/detail/order/SupplierOrderScope"
import type { SalesState } from "@root/generated/contract/presenter/restricted/sales/SalesScope"
import type { SaleDetailState } from "@root/generated/contract/presenter/restricted/sales/detail/SaleDetailScope"
import type { Download } from "@root/generated/contract/br/com/wdc/framework/cube/Download"
import { type SupplierListEvents, SupplierListScreen } from "@root/views/restricted/suppliers/SupplierListView"
import { type SupplierDetailEvents, SupplierDetailScreen } from "@root/views/restricted/suppliers/SupplierDetailView"
import { type SupplierOrderEvents, SupplierOrderScreen } from "@root/views/restricted/suppliers/SupplierOrderView"
import { type SalesEvents, SalesScreen } from "@root/views/restricted/sales/SalesView"
import { type SaleDetailEvents, SaleDetailScreen } from "@root/views/restricted/sales/SaleDetailView"
import { methodsLabel, paymentLabel } from "@root/views/restricted/sales/labels"
import { formatCnpj, formatMoney } from "@root/format"
import { t } from "@root/i18n"
import { button, childViews, click, draw, field, recorder, type } from "./support"
import GlobalSel from "@root/global-sel"
import { PaymentMethod } from "@root/generated/contract/br/com/wdc/petshop/api/sale/PaymentMethod"
import { SaleStatus } from "@root/generated/contract/br/com/wdc/petshop/api/sale/SaleStatus"
import { Period } from "@root/generated/contract/component/periodpicker/Period"
import { SaleSort } from "@root/generated/contract/br/com/wdc/petshop/api/sale/SaleSort"

const SUPPLIER = {
  id: 3,
  name: "Indústria Sabiá Ltda ME",
  cnpj: "48991582000141",
  contact: "Rita",
  phone: "11988887777",
  leadDays: 7,
  productCount: 29,
  openOrders: 2,
}

describe("the suppliers", () => {
  test("the list formats the CNPJ and the phone, searches on Enter and opens a row", () => {
    const { send, sent } = recorder<SupplierListEvents>()
    const state: SupplierListState = { search: "", page: 1, pageSize: 25, rows: [SUPPLIER], total: 1, loading: false }
    const host = draw(() => <SupplierListScreen scope={state} send={send} />)
    expect(host.textContent).toContain(formatCnpj(SUPPLIER.cnpj))
    expect(formatCnpj(SUPPLIER.cnpj)).toBe("48.991.582/0001-41")
    expect(formatCnpj("12abc34501de35")).toBe("12.ABC.345/01DE-35")
    expect(host.textContent).toContain("(11) 98888-7777")
    expect(host.textContent).toContain(t("suppliers.leadDays", { count: "7" }))

    const search = host.querySelector("input[type=search]") as HTMLInputElement
    type(search, "sabiá")
    click(button(host, t("suppliers.list.search")))
    click(host.querySelector(`.${GlobalSel.gridRowClick}`))
    expect(sent).toEqual([
      { event: "onSearch", args: ["sabiá"] },
      { event: "onOpen", args: [3] },
    ])
  })

  test("the record marks what is wrong, edits a contact when it is left, and offers what may be done", () => {
    const { send, sent } = recorder<SupplierDetailEvents>()
    const state: SupplierDetailState = {
      supplier: 3,
      title: SUPPLIER.name,
      name: SUPPLIER.name,
      cnpj: SUPPLIER.cnpj,
      leadDays: "7",
      contacts: [{ key: "c1", name: "Rita", phone: "11988887777", email: "rita@sabia.example" }],
      productCount: 29,
      orders: [{ id: 42, createdAt: "2026-12-01T10:00", status: "SENT", units: 12, total: 15000 }],
      dirty: true,
      canSave: true,
      canDelete: false,
      cnpjError: { key: "suppliers.detail.cnpjInvalid", args: {} },
    }
    const host = draw(() => <SupplierDetailScreen scope={state} send={send} />)
    expect(host.textContent).toContain(t("suppliers.detail.summary", { products: "29", open: "1" }))
    expect(host.textContent).toContain(t("suppliers.detail.cnpjInvalid"))
    expect(host.textContent).toContain("PC-00042")
    expect(host.textContent).toContain(formatMoney(15000))
    expect(() => button(host, t("suppliers.detail.delete"))).toThrow()

    const phone = host.querySelector(`input[aria-label="${t("suppliers.detail.phone")}"]`) as HTMLInputElement
    expect(phone.value).toBe("(11) 98888-7777")
    phone.value = "11 3333-4444"
    phone.dispatchEvent(new Event("change", { bubbles: true }))
    type(field(host, t("suppliers.detail.name")), "Sabiá")
    click(button(host, t("suppliers.detail.save")))
    click(button(host, t("suppliers.detail.newOrder")))
    expect(sent).toEqual([
      { event: "onEditContact", args: ["c1", "phone", "11 3333-4444"] },
      { event: "name", args: ["Sabiá"] },
      { event: "onSave", args: [] },
      { event: "onNewOrder", args: [] },
    ])
  })

  test("a new supplier's record has no orders", () => {
    const { send } = recorder<SupplierDetailEvents>()
    const host = draw(() => <SupplierDetailScreen scope={{ name: "", cnpj: "", leadDays: "7", canSave: true }} send={send} />)
    expect(host.textContent).toContain(t("suppliers.newSupplier"))
    expect(host.textContent).not.toContain(t("suppliers.detail.orders"))
  })

  test("the order dialog draws the picker, totals the items, and offers the steps of its status", () => {
    const { send, sent } = recorder<SupplierOrderEvents>()
    const { draw: stand, drawn } = childViews()
    const state: SupplierOrderState = {
      order: 42,
      supplierName: SUPPLIER.name,
      status: "DRAFT",
      unitName: "São Paulo",
      items: [
        { productId: 1, sku: "FF-1", productName: "Bone", quantity: 4, cost: 300 },
        { productId: 10, sku: "FF-10", productName: "Tank", quantity: 2, cost: 7250 },
      ],
      quantity: "1",
      pickerViewId: "picker-1",
      editable: true,
      canAdd: true,
      canSave: true,
      canSend: true,
    }
    draw(() => <SupplierOrderScreen scope={state} send={send} draw={stand} />)
    const host = document.querySelector("[role=dialog]") as HTMLElement
    expect(drawn.map((each) => each.vsid)).toEqual(["picker-1"])
    expect(host.textContent).toContain(`${t("suppliers.order.units", { count: "6" })} · ${formatMoney(4 * 300 + 2 * 7250)}`)
    expect(host.textContent).toContain("PC-00042")
    type(field(host, t("suppliers.order.quantity")), "3")
    click(button(host, t("suppliers.order.add")))
    const quantity = host.querySelector(`input[aria-label="${t("suppliers.order.quantityOf", { name: "Bone" })}"]`) as HTMLInputElement
    quantity.value = "0"
    quantity.dispatchEvent(new Event("change", { bubbles: true }))
    click(button(host, t("suppliers.order.send")))
    expect(sent).toEqual([
      { event: "quantity", args: ["3"] },
      { event: "onAddItem", args: [] },
      { event: "onSetQuantity", args: [1, 0] },
      { event: "onSend", args: [] },
    ])
    expect(() => button(host, t("suppliers.order.receive"))).toThrow()
  })

  test("a sent order offers only to receive it", () => {
    const { send } = recorder<SupplierOrderEvents>()
    draw(() => (
      <SupplierOrderScreen
        scope={{ order: 42, status: "SENT", items: [], editable: false, canReceive: true }}
        send={send}
        draw={childViews().draw}
      />
    ))
    const host = document.querySelector("[role=dialog]") as HTMLElement
    button(host, t("suppliers.order.receive"))
    expect(() => button(host, t("suppliers.order.send"))).toThrow()
    expect(host.querySelector("input")).toBeNull()
  })
})

const SALE = {
  id: 981,
  at: "2026-12-20T14:05",
  customerName: "",
  sellerName: "Elisa",
  itemCount: 3,
  methods: [PaymentMethod.CREDIT],
  installments: 3,
  status: SaleStatus.PAID,
  total: 12000,
}

describe("the sales", () => {
  test("the words of the methods and the payments", () => {
    expect(methodsLabel(["PIX", "CASH"])).toBe(`${t("sales.method.pix")} + ${t("sales.method.cash")}`)
    expect(methodsLabel(["CREDIT"], 3)).toBe(`${t("sales.method.credit")} 3x`)
    expect(paymentLabel("ON_ACCOUNT", 5000, 1)).toBe(t("sales.payment", { method: t("sales.method.onAccount"), total: formatMoney(5000) }))
  })

  test("the list draws the period, its filters and summary, sorts and exports, and saves the CSV once it comes", () => {
    const { send, sent } = recorder<SalesEvents>()
    const { draw: stand, drawn } = childViews()
    const saved: Download[] = []
    const file = { name: "sales-7d.csv", type: "text/csv", url: "x/1" } as Download
    const state: SalesState = {
      periodPickerViewId: "period-1",
      period: Period.DAYS7,
      methods: ["CASH", "PIX", "DEBIT", "CREDIT", "ON_ACCOUNT"],
      sellers: [{ id: 5, name: "Elisa" }],
      page: 1,
      pageSize: 25,
      sort: [{ field: SaleSort.AT, descending: true }],
      rows: [SALE],
      total: 1,
      sum: 12000,
      export: file,
    }
    const host = draw(() => <SalesScreen scope={state} send={send} draw={stand} save={(download) => saved.push(download)} />)
    expect(drawn.map((each) => each.vsid)).toEqual(["period-1"])
    expect(saved).toEqual([file])
    expect(host.textContent).toContain(t("sales.summary", { count: "1", sum: formatMoney(12000) }))
    expect(host.textContent).toContain("—")
    expect(host.textContent).toContain(`${t("sales.method.credit")} 3x`)
    expect(host.textContent).toContain(t("sales.status.paid"))
    click(button(host, t("sales.exportCsv")))
    expect(sent).toEqual([{ event: "onExport", args: [] }])
  })

  test("the sale's dialog words its items and payments, and offers the refund to whom may", () => {
    const { send, sent } = recorder<SaleDetailEvents>()
    const state: SaleDetailState = {
      sale: 981,
      at: "2026-12-20T14:05",
      unitName: "Curitiba",
      sellerName: "Elisa",
      customerName: "Ana Souza",
      status: "PAID",
      total: 12000,
      items: [
        { kind: "PRODUCT", refId: 1, name: "Bone", quantity: 2, price: 5000, discount: 500, subtotal: 9500 },
        { kind: "SERVICE", refId: 2, name: "Bath", quantity: 1, price: 2500, discount: 0, subtotal: 2500 },
      ],
      payments: [{ method: "CREDIT", amount: 12000, installments: 3 }],
      canCancel: true,
    }
    draw(() => <SaleDetailScreen scope={state} send={send} />)
    const host = document.querySelector("[role=dialog]") as HTMLElement
    expect(host.textContent).toContain(t("sales.detail.titleOf", { id: "981" }))
    expect(host.textContent).toContain(t("sales.detail.customer", { name: "Ana Souza" }))
    expect(host.textContent).toContain(`− ${formatMoney(500)}`)
    expect(host.textContent).toContain(t("sales.kind.service"))
    expect(host.textContent).toContain(paymentLabel("CREDIT", 12000, 3))
    click(button(host, t("sales.detail.cancelSale")))
    click(button(host, t("sales.detail.viewReceipt")))
    expect(sent).toEqual([
      { event: "onCancel", args: [] },
      { event: "onShowReceipt", args: [] },
    ])
  })

  test("with the receipt open, the dialog shows it in a frame with no scripts", () => {
    const { send, sent } = recorder<SaleDetailEvents>()
    const state: SaleDetailState = { sale: 981, status: "PAID", receiptHtml: "<!doctype html><h1>Patas &amp; Cia</h1>" }
    draw(() => <SaleDetailScreen scope={state} send={send} />)
    const frame = document.querySelector("iframe") as HTMLIFrameElement
    expect(frame.getAttribute("sandbox")).toBe("allow-modals allow-same-origin")
    expect(frame.getAttribute("srcdoc")).toContain("Patas &amp; Cia")
    click(button(document.body, t("sales.detail.backToSale")))
    expect(sent).toEqual([{ event: "onHideReceipt", args: [] }])
  })
})

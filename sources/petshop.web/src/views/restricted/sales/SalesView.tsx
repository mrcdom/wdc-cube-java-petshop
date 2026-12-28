// The sales of the unit: the period (a component), the seller and the method, the grid the server sorts and pages,
// the count and the paid ones' sum, and the CSV export (saved once it comes).
import { Show, createEffect, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { SalesEmitter, type SalesState } from "@root/generated/contract/presenter/restricted/sales/SalesScope"
import type { Row } from "@root/generated/contract/presenter/restricted/sales/Row"
import type { Download } from "@root/generated/contract/br/com/wdc/framework/cube/Download"
import { Button, DataGrid, PageHeader, Pagination, Select, type GridColumn } from "@root/components/ui"
import { formatDateTime, formatMoney } from "@root/format"
import { t, tm } from "@root/i18n"
import { type Draw, drawView } from "../../draw"
import { periodLabel } from "../../component/PeriodPickerView"
import { methodLabel, methodsLabel, statusLabel } from "./labels"
import Sel from "./sales-sel"
import { SaleSort } from "@root/generated/contract/br/com/wdc/petshop/api/sale/SaleSort"

const STATUSES: Record<string, string> = {
  DRAFT: Sel.statusDraft,
  PAID: Sel.statusPaid,
  CANCELLED: Sel.statusCancelled,
}

export type SalesEvents = Pick<SalesEmitter, "onSeller" | "onMethod" | "onSort" | "onPage" | "onOpen" | "onExport" | "onRetry">

/** "All" in a filter's choices. */
const ALL = "*" as const

/** The columns: a sortable one's id is the actions' field. */
export const columns = (): GridColumn<Row, SaleSort>[] => [
  { id: "id", sortBy: SaleSort.ID, header: t("sales.col.number"), align: "right", width: "80px", cell: (r) => r.id },
  { id: "at", sortBy: SaleSort.AT, header: t("sales.col.date"), width: "150px", cell: (r) => formatDateTime(r.at) },
  {
    id: "customerName", sortBy: SaleSort.CUSTOMER_NAME,
    header: t("sales.col.customer"),
    width: "minmax(180px, 2fr)",
    cell: (r) => <span>{r.customerName || "—"}</span>,
  },
  { id: "sellerName", sortBy: SaleSort.SELLER_NAME, header: t("sales.col.seller"), width: "minmax(140px, 1fr)", cell: (r) => <span>{r.sellerName}</span> },
  { id: "itemCount", sortBy: SaleSort.ITEM_COUNT, header: t("sales.col.items"), align: "right", width: "80px", cell: (r) => r.itemCount },
  {
    id: "methods",
    header: t("sales.col.payment"),
    width: "minmax(120px, 1fr)",
    cell: (r) => <span>{methodsLabel(r.methods, r.installments ?? 1)}</span>,
  },
  {
    id: "status", sortBy: SaleSort.STATUS,
    header: t("sales.col.status"),
    width: "110px",
    cell: (r) => <strong class={STATUSES[r.status ?? ""]}>{statusLabel(r.status)}</strong>,
  },
  { id: "total", sortBy: SaleSort.TOTAL, header: t("sales.col.total"), align: "right", width: "120px", cell: (r) => formatMoney(r.total) },
]

export function SalesScreen(props: {
  scope: SalesState
  send: SalesEvents
  draw: Draw
  save: (download: Download) => void
}): Element {
  const s = props.scope
  const send = props.send
  // the export is saved once it comes (the host empties it once fetched)
  createEffect(
    () => s.export,
    (file) => {
      if (file) props.save(file)
    },
  )
  const summary = () =>
    s.loading && !(s.rows ?? []).length
      ? t("sales.loading")
      : t("sales.summary", { count: String(s.total ?? 0), sum: formatMoney(s.sum) })
  const sellerOptions = () => [
    { value: ALL, label: t("sales.allSellers") },
    ...(s.sellers ?? []).map((seller) => ({ value: String(seller.id), label: seller.name ?? "" })),
  ]
  const methodOptions = () => [
    { value: ALL, label: t("sales.allMethods") },
    ...(s.methods ?? []).map((method) => ({ value: method, label: methodLabel(method) })),
  ]
  return (
    <div class={Sel.pageFill}>
      <PageHeader
        title={t("sections.sales")}
        subtitle={s.period ? periodLabel(s.period) : ""}
        actions={
          <Button disabled={s.exporting || !s.total} onClick={() => send.onExport()}>
            {s.exporting ? t("sales.exporting") : t("sales.exportCsv")}
          </Button>
        }
      />
      <div class={Sel.toolbar}>
        {props.draw(s.periodPickerViewId)}
        <Select
          label={t("sales.seller")}
          options={sellerOptions()}
          value={s.seller === undefined || s.seller === null ? ALL : String(s.seller)}
          onChange={(value) => send.onSeller(value === ALL ? 0 : Number(value))}
        />
        <Select
          label={t("sales.paymentLabel")}
          options={methodOptions()}
          value={s.method ?? ALL}
          onChange={(value) => send.onMethod(value === ALL ? null : value)}
        />
        <span class={[Sel.toolbarNote, Sel.summary]}>{summary()}</span>
      </div>
      <Show when={s.exportNote}>
        <p class={Sel.notice} role="status">
          {tm(s.exportNote)}
        </p>
      </Show>
      <DataGrid
        ariaLabel={t("sections.sales")}
        columns={columns()}
        rows={s.rows ?? []}
        rowKey={(row) => row.id ?? 0}
        sort={s.sort}
        onSort={(sort) => send.onSort(sort)}
        onRowClick={(row) => send.onOpen(row.id ?? 0)}
        loading={s.loading}
        error={s.error ? tm(s.error.message) : undefined}
        onRetry={() => send.onRetry()}
        empty={t("sales.empty")}
        footer={<Pagination page={s.page ?? 1} pageSize={s.pageSize ?? 25} total={s.total ?? 0} onPage={(page) => send.onPage(page)} />}
      />
    </div>
  )
}

export function SalesView(props: ViewProps): Element {
  return (
    <SalesScreen {...bridge.bindView(props, SalesEmitter)} draw={drawView} save={(download) => bridge.saveDownload(download)} />
  )
}

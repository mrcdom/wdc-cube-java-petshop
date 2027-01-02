// The unit's stock: its figures, the list the server filters, sorts, groups and pages (a group's heading with its sums
// before its rows, the list's totals after the page), the alerts alone, the search, and each product's actions.
import { Show, createEffect, createSignal, type Element } from "solid-js"
import { debounce } from "@solid-primitives/scheduled"
import bridge, { type ViewProps } from "@root/bridge"
import { StockEmitter, type StockState } from "@root/generated/contract/presenter/restricted/stock/StockScope"
import type { Row } from "@root/generated/contract/presenter/restricted/stock/Row"
import type { Group } from "@root/generated/contract/presenter/restricted/stock/Group"
import { Button, Checkbox, DataGrid, MenuButton, PageHeader, Pagination, Select, TextField, type GridColumn } from "@root/components/ui"
import { formatDate, formatMoney } from "@root/format"
import { t, tm } from "@root/i18n"
import { groupingLabel, kindLabel, quantity, statusClass, statusLabel } from "./labels"
import Sel from "./stock-sel"
import { StockMovementKind } from "@root/generated/contract/br/com/wdc/petshop/api/stock/StockMovementKind"
import { StockGrouping } from "@root/generated/contract/br/com/wdc/petshop/api/stock/StockGrouping"
import { StockSort } from "@root/generated/contract/br/com/wdc/petshop/api/stock/StockSort"

export type StockEvents = Pick<
  StockEmitter,
  "onGroup" | "onAlerts" | "onSearch" | "onSort" | "onPage" | "onMove" | "onNewMovement" | "onCount" | "onRefresh"
>

/** How long the typing rests before the search goes. */
export const SEARCH_DELAY = 300

/** No grouping, among the groupings' choices. */
const NONE = "*" as const

/** The movements a row's menu offers. */
const KINDS = Object.values(StockMovementKind)

/** A line of the grid: a product, a group's heading, or the list's totals. */
type Entry = { key: string; row?: Row; group?: Group; totals?: { count: number; quantity: number; shortage: number; value: number } }

/** The page's rows, each group's heading before its first row on the page, the totals after them. */
export function entriesOf(s: StockState): Entry[] {
  const groups = new Map((s.groups ?? []).map((group) => [group.name ?? "", group]))
  const entries: Entry[] = []
  let current: string | undefined
  for (const row of s.rows ?? []) {
    if (row.group !== undefined && row.group !== null && row.group !== current) {
      current = row.group
      const group = groups.get(current)
      if (group) entries.push({ key: `g:${current}`, group })
    }
    entries.push({ key: `p:${row.productId}`, row })
  }
  if (entries.length) {
    entries.push({
      key: "totals",
      totals: { count: s.total ?? 0, quantity: s.sumQuantity ?? 0, shortage: s.sumShortage ?? 0, value: s.sumValue ?? 0 },
    })
  }
  return entries
}

export function StockScreen(props: { scope: StockState; send: StockEvents }): Element {
  const s = props.scope
  const send = props.send
  const [text, setText] = createSignal(s.search ?? "")
  createEffect(
    () => s.search ?? "",
    (search) => {
      setText(search)
    },
  )
  // the typing searches once it rests; Enter, at once
  const later = debounce(() => send.onSearch(text()), SEARCH_DELAY)
  const search = (now: boolean) => {
    later.clear()
    if (now) send.onSearch(text())
    else later()
  }

  // a product's cell, a group's (its sums), or the totals'
  const cell =
    (product: (r: Row) => Element, sum?: (sums: { quantity: number; shortage: number; value: number }) => Element) =>
    (entry: Entry): Element => {
      if (entry.row) return product(entry.row)
      if (!sum) return ""
      if (entry.group) return sum({ quantity: entry.group.quantity ?? 0, shortage: entry.group.shortage ?? 0, value: entry.group.value ?? 0 })
      return entry.totals ? sum(entry.totals) : ""
    }
  const columns = (): GridColumn<Entry, StockSort>[] => [
    { id: "sku", sortBy: StockSort.SKU, header: t("stock.col.sku"), width: "110px", cell: cell((r) => r.sku) },
    {
      id: "productName",
      sortBy: StockSort.PRODUCT_NAME,
      header: t("stock.col.product"),
      width: "minmax(220px, 3fr)",
      cell: (entry) => <span>{entryName(entry)}</span>,
    },
    { id: "categoryName", sortBy: StockSort.CATEGORY_NAME, header: t("stock.col.category"), width: "minmax(140px, 1.4fr)", cell: cell((r) => <span>{r.categoryName}</span>) },
    { id: "supplierName", sortBy: StockSort.SUPPLIER_NAME, header: t("stock.col.supplier"), width: "minmax(140px, 1.4fr)", cell: cell((r) => <span>{r.supplierName}</span>) },
    {
      id: "quantity", sortBy: StockSort.QUANTITY,
      header: t("stock.col.quantity"),
      align: "right",
      width: "90px",
      cell: cell(
        (r) => quantity(r.quantity),
        (sums) => quantity(sums.quantity),
      ),
    },
    { id: "minimum", sortBy: StockSort.MINIMUM, header: t("stock.col.minimum"), align: "right", width: "100px", cell: cell((r) => quantity(r.minimum)) },
    {
      id: "shortage", sortBy: StockSort.SHORTAGE,
      header: t("stock.col.shortage"),
      align: "right",
      width: "100px",
      cell: cell(
        (r) => quantity(r.shortage),
        (sums) => quantity(sums.shortage),
      ),
    },
    {
      id: "status", sortBy: StockSort.STATUS,
      header: t("stock.col.status"),
      width: "110px",
      cell: cell((r) => <strong class={statusClass(r.status)}>{statusLabel(r.status)}</strong>),
    },
    { id: "cost", sortBy: StockSort.COST, header: t("stock.col.cost"), align: "right", width: "110px", cell: cell((r) => formatMoney(r.cost)) },
    {
      id: "value", sortBy: StockSort.VALUE,
      header: t("stock.col.value"),
      align: "right",
      width: "130px",
      cell: cell(
        (r) => formatMoney(r.value),
        (sums) => formatMoney(sums.value),
      ),
    },
    { id: "batch", sortBy: StockSort.BATCH, header: t("stock.col.batch"), width: "100px", cell: cell((r) => <span>{r.batch}</span>) },
    { id: "expires", sortBy: StockSort.EXPIRES, header: t("stock.col.expires"), width: "110px", cell: cell((r) => (r.expires ? formatDate(r.expires) : "")) },
    {
      id: "actions",
      header: "",
      align: "center",
      width: "110px",
      cell: cell((r) => (
        <MenuButton
          label={t("stock.actions")}
          ariaLabel={t("stock.actionsOf", { name: r.productName ?? "" })}
          actions={KINDS.map((kind) => ({ label: kindLabel(kind), onSelect: () => send.onMove(r.productId ?? 0, kind) }))}
        />
      )),
    },
  ]
  const groupOptions = () => [
    { value: NONE, label: t("stock.noGrouping") },
    ...Object.values(StockGrouping).map((group) => ({ value: group, label: groupingLabel(group) })),
  ]
  const shown = () => {
    const values = { count: String(s.total ?? 0), qty: quantity(s.total) }
    return s.alerts ? t("stock.shownAlerts", values) : t("stock.shown", values)
  }
  const products = (count: number | undefined) => t("stock.products", { count: String(count ?? 0), qty: quantity(count) })
  return (
    <div class={Sel.pageFill}>
      <PageHeader
        title={t("stock.title")}
        subtitle={s.unitName ? t("stock.unit", { name: s.unitName }) : undefined}
        actions={
          <>
            <Button onClick={() => send.onCount()}>{t("stock.count")}</Button>
            <Button variant="primary" onClick={() => send.onNewMovement()}>
              {t("stock.newMovement")}
            </Button>
          </>
        }
      />
      <div class={[Sel.kpis, Sel.stockKpis]}>
        <div class={Sel.kpi}>
          <strong>{quantity(s.productCount)}</strong>
          <span>{t("stock.kpiProducts")}</span>
        </div>
        <div class={Sel.kpi}>
          <strong>{formatMoney(s.totalValue)}</strong>
          <span>{t("stock.kpiValue")}</span>
        </div>
        <div class={[Sel.kpi, Sel.kpiWarn]}>
          <strong>{products(s.alertCount)}</strong>
          <span>{t("stock.kpiAlerts")}</span>
        </div>
        <div class={[Sel.kpi, Sel.kpiDanger]}>
          <strong>{products(s.zeroCount)}</strong>
          <span>{t("stock.kpiZero")}</span>
        </div>
      </div>
      <div class={Sel.toolbar}>
        <TextField
          class={[Sel.toolbarSearch, Sel.search]}
          type="search"
          placeholder={t("stock.col.product")}
          value={text()}
          onInput={(value) => {
            setText(value)
            search(false)
          }}
          onEnter={() => search(true)}
        />
        <Select
          label={t("stock.groupBy")}
          options={groupOptions()}
          value={s.group ?? NONE}
          onChange={(value) => send.onGroup(value === NONE ? null : value)}
        />
        <Checkbox label={t("stock.alertsOnly")} checked={!!s.alerts} onChange={(value) => send.onAlerts(value ? 1 : 0)} />
        <Button size="sm" variant="ghost" onClick={() => send.onRefresh()}>
          {t("stock.refresh")}
        </Button>
        <Show when={!s.loading || (s.rows ?? []).length}>
          <span class={Sel.toolbarNote}>{shown()}</span>
        </Show>
      </div>
      <DataGrid
        ariaLabel={t("stock.title")}
        columns={columns()}
        rows={entriesOf(s)}
        rowKey={(entry) => entry.key}
        rowClass={(entry) => rowClassOf(entry)}
        sort={s.sort}
        onSort={(sort) => send.onSort(sort)}
        loading={s.loading}
        error={s.error ? tm(s.error.message) : undefined}
        onRetry={() => send.onRefresh()}
        empty={s.alerts ? t("stock.emptyAlerts") : t("stock.emptyUnit")}
        footer={<Pagination page={s.page ?? 1} pageSize={s.pageSize ?? 50} total={s.total ?? 0} onPage={(page) => send.onPage(page)} />}
      />
    </div>
  )
}

export function StockView(props: ViewProps): Element {
  return <StockScreen {...bridge.bindView(props, StockEmitter)} />
}

/** An entry's name in the first column: the product, the group with its count, or the totals. */
function entryName(entry: Entry): string {
  if (entry.row) return entry.row.productName ?? ""
  if (entry.group) return `${entry.group.name || "—"} (${quantity(entry.group.count)})`
  return t("components.ui.total", { count: quantity(entry.totals?.count) })
}

/** An entry's row: a group's heading, the totals, or a plain product. */
function rowClassOf(entry: Entry) {
  if (entry.group) return Sel.group
  return entry.totals ? Sel.totals : undefined
}

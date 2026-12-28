// The customers' list: the search (sent once the typing stops, or on Enter), the situation and unit filters with their
// counts, the grid the server sorts and pages, and the registration of a new customer.
import { Show, createEffect, createSignal, onCleanup, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  CustomerListEmitter,
  type CustomerListState,
} from "@root/generated/contract/presenter/restricted/customers/list/CustomerListScope"
import type { Row } from "@root/generated/contract/presenter/restricted/customers/list/Row"
import { Button, DataGrid, PageHeader, Pagination, Select, TextField, type GridColumn, type GridSort } from "@root/components/ui"
import { formatCpf, formatMoney, formatNumber, formatPhone } from "@root/format"
import { t, tm, type MessageKey } from "@root/i18n"
import { segmentOf, situationLabel } from "./labels"
import Sel from "./customers-sel"
import { CustomerSituation } from "@root/generated/contract/br/com/wdc/petshop/api/customer/CustomerSituation"

export type CustomerListEvents = Pick<
  CustomerListEmitter,
  | "onSearch"
  | "onSituation"
  | "onUnit"
  | "onSort"
  | "onPage"
  | "onClearFilters"
  | "onRetry"
  | "onNew"
  | "onOpen"
>

/** How long the typing rests before the search goes. */
export const SEARCH_DELAY = 400

/** The situations, in the filter's order. */
const SITUATIONS = Object.values(CustomerSituation)

/** "All" in a filter's choices. */
const SITUATION_CLASSES: Record<string, string> = {
  ACTIVE: Sel.situationActive,
  INACTIVE: Sel.situationInactive,
  DEBTOR: Sel.situationDebtor,
}

const ALL = "*" as const

/** A filter's label with its count, when known: "Active (1,204)". */
function withCount(label: string, count: number | undefined): string {
  return count === undefined ? label : t("customers.list.withCount", { label, qty: formatNumber(count) })
}

/** The order's terms (`field:asc`) as the grid's, and back. */
export const gridSortOf = (sort: readonly string[] | undefined): GridSort[] =>
  (sort ?? []).map((term) => {
    const [field, direction] = term.split(":")
    return { field: field ?? "", desc: direction === "desc" }
  })
export const sortTextOf = (sort: readonly GridSort[]): string =>
  sort.map((term) => `${term.field}:${term.desc ? "desc" : "asc"}`).join(",")

/** The columns: a sortable one's id is the actions' field. */
export const columns = (): GridColumn<Row>[] => [
  { id: "name", header: t("customers.columns.name"), sortable: true, width: "minmax(200px, 2fr)", cell: (r) => <span>{r.name}</span> },
  { id: "cpf", header: t("customers.columns.cpf"), sortable: true, width: "140px", cell: (r) => formatCpf(r.cpf) },
  { id: "phone", header: t("customers.columns.phone"), width: "150px", cell: (r) => formatPhone(r.phone) },
  { id: "email", header: t("customers.columns.email"), width: "minmax(180px, 2fr)", cell: (r) => <span>{r.email}</span> },
  { id: "unitName", header: t("customers.columns.unit"), sortable: true, width: "140px", cell: (r) => r.unitName },
  { id: "petCount", header: t("customers.columns.pets"), sortable: true, align: "right", width: "80px", cell: (r) => r.petCount },
  {
    id: "situation",
    header: t("customers.columns.situation"),
    sortable: true,
    width: "110px",
    cell: (r) => <strong class={SITUATION_CLASSES[r.situation ?? ""]}>{situationLabel(r.situation)}</strong>,
  },
  {
    id: "balance",
    header: t("customers.columns.balance"),
    sortable: true,
    align: "right",
    width: "120px",
    cell: (r) => (
      <span class={(r.balance ?? 0) < 0 ? Sel.textDanger : undefined}>{r.balance ? formatMoney(r.balance) : "—"}</span>
    ),
  },
]

export function CustomerListScreen(props: { scope: CustomerListState; send: CustomerListEvents }): Element {
  const s = props.scope
  const send = props.send
  // the search box is the view's while the user types; what the presentation applies comes back into it
  const [text, setText] = createSignal(s.search ?? "")
  createEffect(
    () => s.search ?? "",
    (search) => {
      setText(search)
    },
  )
  let timer: ReturnType<typeof setTimeout> | undefined
  const search = (now: boolean) => {
    clearTimeout(timer)
    if (now) send.onSearch(text())
    else timer = setTimeout(() => send.onSearch(text()), SEARCH_DELAY)
  }
  onCleanup(() => clearTimeout(timer))

  const filtered = () => !!s.search || !!s.situation || s.unit !== undefined
  const situationOptions = () => {
    const counts = s.situationCounts ?? []
    const all = counts.length ? counts.reduce((sum, each) => sum + (each.count ?? 0), 0) : undefined
    return [
      { value: ALL, label: withCount(t("customers.list.allStatuses"), all) },
      ...SITUATIONS.map((code) => ({
        value: code,
        label: withCount(t(`customers.statuses.${segmentOf(code)}` as MessageKey), counts.find((each) => each.situation === code)?.count),
      })),
    ]
  }
  const unitOptions = () => {
    const units = s.units ?? []
    const known = units.every((unit) => unit.count !== undefined && unit.count !== null)
    const all = units.length && known ? units.reduce((sum, unit) => sum + (unit.count ?? 0), 0) : undefined
    return [
      { value: ALL, label: withCount(t("customers.list.allUnits"), all) },
      ...units.map((unit) => ({ value: String(unit.id), label: withCount(unit.name ?? "", unit.count ?? undefined) })),
    ]
  }
  const countLabel = () =>
    s.loading && !(s.rows ?? []).length
      ? t("customers.loading")
      : t("customers.list.count", { count: String(s.total ?? 0), total: formatNumber(s.total ?? 0) })
  return (
    <div class={Sel.pageFill}>
      <PageHeader
        title={t("customers.title")}
        subtitle={countLabel()}
        actions={
          <Show when={s.canCreate}>
            <Button variant="primary" onClick={() => send.onNew()}>
              {t("customers.list.new")}
            </Button>
          </Show>
        }
      />
      <div class={Sel.toolbar}>
        <TextField
          class={Sel.toolbarSearch}
          type="search"
          placeholder={t("customers.list.searchPlaceholder")}
          value={text()}
          onInput={(value) => {
            setText(value)
            search(false)
          }}
          onEnter={() => search(true)}
        />
        <Select
          ariaLabel={t("customers.list.statusAria")}
          options={situationOptions()}
          value={s.situation ?? ALL}
          onChange={(value) => send.onSituation(value === ALL ? null : value)}
        />
        <Select
          ariaLabel={t("customers.list.unitAria")}
          options={unitOptions()}
          value={s.unit === undefined || s.unit === null ? ALL : String(s.unit)}
          onChange={(value) => send.onUnit(value === ALL ? 0 : Number(value))}
        />
        <Button disabled={!filtered()} onClick={() => send.onClearFilters()}>
          {t("customers.list.clearFilters")}
        </Button>
        <span class={Sel.toolbarNote}>{t("customers.list.rowHint")}</span>
      </div>
      <DataGrid
        ariaLabel={t("customers.list.gridAria")}
        columns={columns()}
        rows={s.rows ?? []}
        rowKey={(row) => row.id ?? 0}
        sort={gridSortOf(s.sort)}
        onSort={(sort) => send.onSort(sortTextOf(sort))}
        onRowClick={(row) => send.onOpen(row.id ?? 0)}
        loading={s.loading}
        error={s.error ? tm(s.error.message) : undefined}
        onRetry={() => send.onRetry()}
        empty={filtered() ? t("customers.list.emptyFiltered") : t("customers.list.empty")}
        footer={
          <Pagination
            page={s.page ?? 1}
            pageSize={s.pageSize ?? 25}
            total={s.total ?? 0}
            onPage={(page) => send.onPage(page)}
          />
        }
      />
    </div>
  )
}

export function CustomerListView(props: ViewProps): Element {
  return <CustomerListScreen {...bridge.bindView(props, CustomerListEmitter)} />
}

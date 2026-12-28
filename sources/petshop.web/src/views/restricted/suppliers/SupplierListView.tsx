// The suppliers' list, by name: the search (on Enter), the grid the server pages, and the registration of a new one.
import { Show, createEffect, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  SupplierListEmitter,
  type SupplierListState,
} from "@root/generated/contract/presenter/restricted/suppliers/list/SupplierListScope"
import type { Row } from "@root/generated/contract/presenter/restricted/suppliers/list/Row"
import { Button, DataGrid, PageHeader, Pagination, TextField, type GridColumn } from "@root/components/ui"
import { formatCnpj, formatPhone } from "@root/format"
import { t, tm } from "@root/i18n"
import Sel from "./suppliers-sel"

export type SupplierListEvents = Pick<
  SupplierListEmitter,
  "onSearch" | "onClearSearch" | "onPage" | "onRetry" | "onNew" | "onOpen"
>

export const columns = (): GridColumn<Row>[] => [
  { id: "name", header: t("suppliers.list.colSupplier"), width: "minmax(220px, 2fr)", cell: (r) => <span>{r.name}</span> },
  { id: "cnpj", header: t("suppliers.list.colCnpj"), width: "170px", cell: (r) => formatCnpj(r.cnpj) },
  { id: "contact", header: t("suppliers.list.colContact"), width: "minmax(140px, 1fr)", cell: (r) => <span>{r.contact}</span> },
  { id: "phone", header: t("suppliers.list.colPhone"), width: "150px", cell: (r) => formatPhone(r.phone) },
  {
    id: "lead",
    header: t("suppliers.list.colLead"),
    align: "right",
    width: "90px",
    cell: (r) => t("suppliers.leadDays", { count: String(r.leadDays ?? 0) }),
  },
  { id: "products", header: t("suppliers.list.colProducts"), align: "right", width: "100px", cell: (r) => r.productCount },
  {
    id: "open",
    header: t("suppliers.list.colOpen"),
    align: "right",
    width: "110px",
    cell: (r) => <span class={(r.openOrders ?? 0) > 0 ? Sel.textWarn : undefined}>{r.openOrders}</span>,
  },
]

export function SupplierListScreen(props: { scope: SupplierListState; send: SupplierListEvents }): Element {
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
  return (
    <div class={Sel.pageFill}>
      <PageHeader
        title={t("suppliers.title")}
        subtitle={t("suppliers.total", { count: String(s.total ?? 0) })}
        actions={
          <Button variant="primary" onClick={() => send.onNew()}>
            {t("suppliers.newSupplier")}
          </Button>
        }
      />
      <div class={Sel.toolbar}>
        <TextField
          class={Sel.toolbarSearch}
          type="search"
          placeholder={t("suppliers.list.searchPlaceholder")}
          value={text()}
          onInput={setText}
          onEnter={() => send.onSearch(text())}
        />
        <Button onClick={() => send.onSearch(text())}>{t("suppliers.list.search")}</Button>
        <Show when={s.search}>
          <Button variant="ghost" onClick={() => send.onClearSearch()}>
            {t("suppliers.list.clearSearch")}
          </Button>
        </Show>
      </div>
      <DataGrid
        ariaLabel={t("suppliers.title")}
        columns={columns()}
        rows={s.rows ?? []}
        rowKey={(row) => row.id ?? 0}
        onRowClick={(row) => send.onOpen(row.id ?? 0)}
        loading={s.loading}
        error={s.error ? tm(s.error.message) : undefined}
        onRetry={() => send.onRetry()}
        empty={s.search ? t("suppliers.list.emptySearch") : t("suppliers.list.empty")}
        footer={
          <Pagination page={s.page ?? 1} pageSize={s.pageSize ?? 25} total={s.total ?? 0} onPage={(page) => send.onPage(page)} />
        }
      />
    </div>
  )
}

export function SupplierListView(props: ViewProps): Element {
  return <SupplierListScreen {...bridge.bindView(props, SupplierListEmitter)} />
}

// The record's History tab: what they spent, their visits and the last one, and the visits and purchases in one grid,
// the most recent first.
import { type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  CustomerHistoryTabEmitter,
  type CustomerHistoryTabState,
} from "@root/generated/contract/presenter/restricted/customers/detail/CustomerHistoryTabScope"
import type { HistoryEvent } from "@root/generated/contract/presenter/restricted/customers/detail/HistoryEvent"
import { DataGrid, type GridColumn } from "@root/components/ui"
import { formatDateTime, formatMoney } from "@root/format"
import { t, tm } from "@root/i18n"
import { methodLabel, saleStatusLabel, visitStatusLabel } from "./labels"
import Sel from "./customers-sel"
import { HistoryKind } from "@root/generated/contract/presenter/restricted/customers/detail/HistoryKind"

export type CustomerHistoryTabEvents = Pick<CustomerHistoryTabEmitter, "onRetry">

/** What an event was: "Rex: Bath, Grooming (Davi)", or "3 items · Pix, cash". */
export function describe(event: HistoryEvent): string {
  if (event.kind === HistoryKind.VISIT) {
    const who = event.professionalName ? ` (${event.professionalName})` : ""
    return `${event.petName ?? ""}: ${(event.serviceNames ?? []).join(", ")}${who}`
  }
  const methods = (event.methods ?? []).map(methodLabel).join(", ")
  const items = t("customers.history.items", { count: String(event.itemCount ?? 0) })
  return methods ? `${items} · ${methods}` : items
}

const columns = (): GridColumn<HistoryEvent>[] => [
  { id: "date", header: t("customers.history.columns.date"), width: "150px", cell: (e) => formatDateTime(e.at) },
  {
    id: "kind",
    header: t("customers.history.columns.kind"),
    width: "120px",
    cell: (e) => (
      <strong class={e.kind === HistoryKind.SALE ? Sel.textInfo : Sel.textOk}>
        {e.kind === HistoryKind.SALE ? t("customers.history.sale") : t("customers.history.visit")}
      </strong>
    ),
  },
  {
    id: "description",
    header: t("customers.history.columns.description"),
    width: "minmax(240px, 3fr)",
    cell: (e) => <span>{describe(e)}</span>,
  },
  {
    id: "situation",
    header: t("customers.history.columns.situation"),
    width: "120px",
    cell: (e) => (e.kind === HistoryKind.SALE ? saleStatusLabel(e.saleStatus) : visitStatusLabel(e.visitStatus)),
  },
  {
    id: "amount",
    header: t("customers.history.columns.amount"),
    align: "right",
    width: "120px",
    cell: (e) => formatMoney(e.amount),
  },
]

export function CustomerHistoryTabScreen(props: {
  scope: CustomerHistoryTabState
  send: CustomerHistoryTabEvents
}): Element {
  const s = props.scope
  return (
    <div class={[Sel.flexCol, Sel.gap12]}>
      <div class={Sel.kpis}>
        <div class={Sel.kpi}>
          <strong>{s.spent ? formatMoney(s.spent) : "—"}</strong>
          <span>{t("customers.history.spent")}</span>
        </div>
        <div class={Sel.kpi}>
          <strong>{s.visitCount ?? 0}</strong>
          <span>{t("customers.history.visits")}</span>
        </div>
        <div class={Sel.kpi}>
          <strong>{s.lastVisit ? formatDateTime(s.lastVisit) : "—"}</strong>
          <span>{t("customers.history.lastVisit")}</span>
        </div>
      </div>
      <DataGrid
        ariaLabel={t("customers.history.gridAria")}
        class={Sel.historyGrid}
        columns={columns()}
        rows={s.events ?? []}
        rowKey={(event) => event.key ?? ""}
        loading={s.loading}
        error={s.error ? tm(s.error.message) : undefined}
        onRetry={() => props.send.onRetry()}
        empty={t("customers.history.empty")}
      />
    </div>
  )
}

export function CustomerHistoryTabView(props: ViewProps): Element {
  return <CustomerHistoryTabScreen {...bridge.bindView(props, CustomerHistoryTabEmitter)} />
}

// A supplier's record: the registration (the company and its contacts) beside its purchase orders.
import { For, Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  SupplierDetailEmitter,
  type SupplierDetailState,
} from "@root/generated/contract/presenter/restricted/suppliers/detail/SupplierDetailScope"
import type { ContactLine } from "@root/generated/contract/presenter/restricted/suppliers/detail/ContactLine"
import type { OrderLine } from "@root/generated/contract/presenter/restricted/suppliers/detail/OrderLine"
import { Badge, Button, Card, DataGrid, Fieldset, PageHeader, TextField, type GridColumn } from "@root/components/ui"
import { formatCnpj, formatDate, formatMoney, formatPhone } from "@root/format"
import { t, tm } from "@root/i18n"
import { ORDER_TONES, orderNumber, orderStatusLabel } from "./labels"
import Sel from "./suppliers-sel"

export type SupplierDetailEvents = Pick<
  SupplierDetailEmitter,
  | "onSyncName"
  | "onSyncCnpj"
  | "onSyncLead"
  | "onEditContact"
  | "onAddContact"
  | "onRemoveContact"
  | "onSave"
  | "onDiscard"
  | "onDelete"
  | "onBack"
  | "onOpenOrder"
  | "onNewOrder"
  | "onRetry"
>

const orderColumns = (): GridColumn<OrderLine>[] => [
  { id: "number", header: t("suppliers.detail.colOrder"), width: "100px", cell: (o) => orderNumber(o.id) },
  { id: "date", header: t("suppliers.detail.colDate"), width: "105px", cell: (o) => formatDate(o.createdAt) },
  {
    id: "status",
    header: t("suppliers.detail.colStatus"),
    width: "105px",
    cell: (o) => <Badge tone={ORDER_TONES[o.status ?? ""] ?? "neutral"}>{orderStatusLabel(o.status)}</Badge>,
  },
  { id: "items", header: t("suppliers.detail.colItems"), align: "right", width: "64px", cell: (o) => o.units },
  {
    id: "total",
    header: t("suppliers.detail.colTotal"),
    align: "right",
    width: "minmax(100px, 1fr)",
    cell: (o) => formatMoney(o.total),
  },
]

export function SupplierDetailScreen(props: { scope: SupplierDetailState; send: SupplierDetailEvents }): Element {
  const s = props.scope
  const send = props.send
  const isNew = () => s.supplier === undefined || s.supplier === null
  const heading = () => (isNew() ? t("suppliers.newSupplier") : s.title || t("suppliers.supplier"))
  const openOrders = () => (s.orders ?? []).filter((order) => order.status !== "RECEIVED").length
  const summary = () =>
    s.loading
      ? t("suppliers.detail.loading")
      : isNew()
        ? t("suppliers.detail.newRecord")
        : t("suppliers.detail.summary", { products: String(s.productCount ?? 0), open: String(openOrders()) })
  const edit = (row: ContactLine, field: "name" | "phone" | "email") => (event: Event) =>
    send.onEditContact(row.key ?? "", field, (event.currentTarget as HTMLInputElement).value)
  return (
    <div class={[Sel.flexCol, Sel.gap12]}>
      <PageHeader
        title={heading()}
        subtitle={summary()}
        actions={
          <>
            <Button onClick={() => send.onBack()}>{t("suppliers.detail.back")}</Button>
            <Show when={s.canDelete}>
              <Button variant="danger" onClick={() => send.onDelete()}>
                {t("suppliers.detail.delete")}
              </Button>
            </Show>
          </>
        }
      />
      <Show when={s.error}>
        <p class={Sel.formError} role="alert">
          {tm(s.error?.message)}{" "}
          <Button size="sm" onClick={() => send.onRetry()}>
            {t("components.ui.retry")}
          </Button>
        </p>
      </Show>
      <Show when={s.notice}>
        <p class={Sel.notice} role="status">
          {tm(s.notice)}
        </p>
      </Show>
      <div class={Sel.columns}>
        <Card title={t("suppliers.detail.data")}>
          <div class={[Sel.flexCol, Sel.gap12]}>
            <Fieldset legend={t("suppliers.detail.company")}>
              <div class={Sel.formGrid}>
                <TextField
                  class={Sel.formSpan12}
                  label={t("suppliers.detail.name")}
                  value={s.name ?? ""}
                  onInput={(value) => send.onSyncName(value)}
                  error={s.nameError ? tm(s.nameError) : undefined}
                />
                <TextField
                  class={Sel.formSpan8}
                  label={t("suppliers.detail.cnpj")}
                  value={formatCnpj(s.cnpj)}
                  onInput={(value) => send.onSyncCnpj(value)}
                  error={s.cnpjError ? tm(s.cnpjError) : undefined}
                />
                <TextField
                  class={Sel.formSpan4}
                  label={t("suppliers.detail.leadDays")}
                  value={s.leadDays ?? ""}
                  onInput={(value) => send.onSyncLead(value)}
                  error={s.leadError ? tm(s.leadError) : undefined}
                />
              </div>
            </Fieldset>
            <Fieldset legend={t("suppliers.detail.contacts")}>
              <div class={Sel.contacts}>
                <div class={Sel.contactsHead}>
                  <span>{t("suppliers.detail.name")}</span>
                  <span>{t("suppliers.detail.phone")}</span>
                  <span>{t("suppliers.detail.email")}</span>
                  <span />
                </div>
                <For each={s.contacts ?? []} fallback={<p class={Sel.textSecondary}>{t("suppliers.detail.noContacts")}</p>}>
                  {(row) => (
                    <div class={Sel.contactsRow}>
                      <input class={Sel.input} aria-label={t("suppliers.detail.contactName")} value={row.name ?? ""} onChange={edit(row, "name")} />
                      <input class={Sel.input} aria-label={t("suppliers.detail.phone")} value={formatPhone(row.phone)} onChange={edit(row, "phone")} />
                      <input class={Sel.input} aria-label={t("suppliers.detail.email")} value={row.email ?? ""} onChange={edit(row, "email")} />
                      <button
                        type="button"
                        class={Sel.iconBtn}
                        aria-label={t("suppliers.detail.removeContact")}
                        onClick={() => send.onRemoveContact(row.key ?? "")}
                      >
                        ✕
                      </button>
                    </div>
                  )}
                </For>
                <Show when={s.contactsError}>
                  <span class={Sel.fieldError}>{tm(s.contactsError)}</span>
                </Show>
                <div>
                  <Button size="sm" variant="ghost" onClick={() => send.onAddContact()}>
                    {t("suppliers.detail.addContact")}
                  </Button>
                </div>
              </div>
            </Fieldset>
            <div class={Sel.formActions}>
              <Button disabled={!s.dirty || s.saving} onClick={() => send.onDiscard()}>
                {t("suppliers.detail.discard")}
              </Button>
              <Button variant="primary" disabled={!s.canSave} onClick={() => send.onSave()}>
                {s.saving ? t("suppliers.detail.saving") : t("suppliers.detail.save")}
              </Button>
            </div>
          </div>
        </Card>
        <Show when={!isNew()}>
          <Card
            title={t("suppliers.detail.orders")}
            actions={
              <Button size="sm" variant="primary" onClick={() => send.onNewOrder()}>
                {t("suppliers.detail.newOrder")}
              </Button>
            }
          >
            <DataGrid
              class={Sel.ordersGrid}
              ariaLabel={t("suppliers.detail.ordersGrid")}
              columns={orderColumns()}
              rows={s.orders ?? []}
              rowKey={(order) => order.id ?? 0}
              loading={s.ordersLoading}
              onRowClick={(order) => send.onOpenOrder(order.id ?? 0)}
              empty={t("suppliers.detail.noOrders")}
            />
          </Card>
        </Show>
      </div>
    </div>
  )
}

export function SupplierDetailView(props: ViewProps): Element {
  return <SupplierDetailScreen {...bridge.bindView(props, SupplierDetailEmitter)} />
}

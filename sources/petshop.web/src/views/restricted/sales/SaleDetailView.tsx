// A sale, in a dialog over the list: its header, items, payments and total, its cancellation (a manager refunds a paid
// sale) and its receipt, the server's HTML in a frame with no scripts, to read and print.
import { For, Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  SaleDetailEmitter,
  type SaleDetailState,
} from "@root/generated/contract/presenter/restricted/sales/detail/SaleDetailScope"
import type { ItemLine } from "@root/generated/contract/presenter/restricted/sales/detail/ItemLine"
import { Badge, Button, DataGrid, DialogFrame, type GridColumn } from "@root/components/ui"
import { formatDateTime, formatMoney } from "@root/format"
import { t, tm } from "@root/i18n"
import { STATUS_TONES, kindLabel, paymentLabel, statusLabel } from "./labels"
import "./sales.css"

export type SaleDetailEvents = Pick<SaleDetailEmitter, "onClose" | "onCancel" | "onShowReceipt" | "onHideReceipt" | "onRetry">

const itemColumns = (): GridColumn<ItemLine>[] => [
  { id: "name", header: t("sales.col.item"), width: "minmax(200px, 3fr)", cell: (i) => <span>{i.name}</span> },
  { id: "kind", header: t("sales.col.kind"), width: "100px", cell: (i) => kindLabel(i.kind) },
  { id: "qty", header: t("sales.col.qty"), align: "right", width: "70px", cell: (i) => i.quantity },
  { id: "price", header: t("sales.col.price"), align: "right", width: "110px", cell: (i) => formatMoney(i.price) },
  {
    id: "discount",
    header: t("sales.col.discount"),
    align: "right",
    width: "100px",
    cell: (i) => (i.discount ? `− ${formatMoney(i.discount)}` : ""),
  },
  { id: "subtotal", header: t("sales.col.subtotal"), align: "right", width: "110px", cell: (i) => formatMoney(i.subtotal) },
]

export function SaleDetailScreen(props: { scope: SaleDetailState; send: SaleDetailEvents }): Element {
  const s = props.scope
  const send = props.send
  let frame: HTMLIFrameElement | undefined
  const title = () => (s.sale ? t("sales.detail.titleOf", { id: String(s.sale) }) : t("sales.detail.title"))
  const headline = () =>
    [formatDateTime(s.at), s.unitName, s.sellerName ? t("sales.detail.seller", { name: s.sellerName }) : ""]
      .filter(Boolean)
      .join(" · ")
  return (
    <DialogFrame title={title()} size="lg" onClose={() => send.onClose()}>
      <Show
        when={!s.receiptHtml}
        fallback={
          <div class="stack">
            {/* no scripts: the receipt is the server's HTML, only to read and print */}
            <iframe
              ref={(el) => (frame = el)}
              class="receipt-frame"
              title={t("sales.detail.receipt")}
              sandbox="allow-modals allow-same-origin"
              srcdoc={s.receiptHtml}
            />
            <div class="form-actions">
              <Button onClick={() => send.onHideReceipt()}>{t("sales.detail.backToSale")}</Button>
              <Button variant="primary" onClick={() => frame?.contentWindow?.print()}>
                {t("sales.detail.print")}
              </Button>
            </div>
          </div>
        }
      >
        <div class="stack">
          <Show when={s.error}>
            <p class="form-error" role="alert">
              {tm(s.error?.message)}{" "}
              <Show when={s.sale}>
                <Button size="sm" onClick={() => send.onRetry()}>
                  {t("sales.detail.retry")}
                </Button>
              </Show>
            </p>
          </Show>
          <div class="row">
            <span class="muted">{s.loading ? t("sales.loading") : headline()}</span>
            <div class="spacer" />
            <Show when={s.status}>
              <Badge tone={STATUS_TONES[s.status ?? ""] ?? "neutral"}>{statusLabel(s.status)}</Badge>
            </Show>
          </div>
          <div>{s.customerName ? t("sales.detail.customer", { name: s.customerName }) : t("sales.detail.noCustomer")}</div>
          <DataGrid
            class="sale-items"
            ariaLabel={t("sales.detail.items")}
            columns={itemColumns()}
            rows={s.items ?? []}
            loading={s.loading}
            empty=""
          />
          <div class="sale-foot">
            <div>
              <div class="field-label">{t("sales.paymentLabel")}</div>
              <For each={s.payments ?? []}>
                {(payment) => <div>{paymentLabel(payment.method, payment.amount, payment.installments)}</div>}
              </For>
            </div>
            <div class="sale-total">
              <span>{t("sales.col.total")}</span>
              <strong>{formatMoney(s.total)}</strong>
            </div>
          </div>
          <div class="form-actions">
            <Show when={s.canCancel}>
              <Button variant="danger" disabled={s.cancelling} onClick={() => send.onCancel()}>
                {s.cancelling ? t("sales.detail.cancelling") : t("sales.detail.cancelSale")}
              </Button>
            </Show>
            <Button disabled={s.loadingReceipt || s.loading || !s.status} onClick={() => send.onShowReceipt()}>
              {s.loadingReceipt ? t("sales.detail.opening") : t("sales.detail.viewReceipt")}
            </Button>
            <Button variant="primary" onClick={() => send.onClose()}>
              {t("common.close")}
            </Button>
          </div>
        </div>
      </Show>
    </DialogFrame>
  )
}

export function SaleDetailView(props: ViewProps): Element {
  return <SaleDetailScreen {...bridge.bindView(props, SaleDetailEmitter)} />
}

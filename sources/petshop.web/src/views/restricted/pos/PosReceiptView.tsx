// The receipt of the sale just taken, in a dialog: the server's HTML in a frame with no scripts, to print; closing it
// starts a new sale.
import { Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  PosReceiptEmitter,
  type PosReceiptState,
} from "@root/generated/contract/presenter/restricted/pos/receipt/PosReceiptScope"
import { Button, DialogFrame } from "@root/components/ui"
import { t, tm } from "@root/i18n"
import Sel from "./pos-sel"
import SalesSel from "@root/views/restricted/sales/sales-sel"

export type PosReceiptEvents = Pick<PosReceiptEmitter, "onClose" | "onRetry">

export function PosReceiptScreen(props: { scope: PosReceiptState; send: PosReceiptEvents }): Element {
  const s = props.scope
  const send = props.send
  let frame: HTMLIFrameElement | undefined
  return (
    <DialogFrame
      title={s.receiptSale ? t("pos.receipt.titleOf", { id: String(s.receiptSale) }) : t("pos.receipt.title")}
      size="lg"
      onClose={() => send.onClose()}
    >
      <div class={[Sel.flexCol, Sel.gap12]}>
        <Show when={s.error}>
          <p class={Sel.formError} role="alert">
            {tm(s.error)}{" "}
            <Show when={s.receiptSale}>
              <Button size="sm" onClick={() => send.onRetry()}>
                {t("pos.retry")}
              </Button>
            </Show>
          </p>
        </Show>
        <Show when={s.html} fallback={<p class={Sel.textSecondary}>{s.loading ? t("pos.receipt.generating") : ""}</p>}>
          {/* no scripts: the receipt is the server's HTML, only to read and print */}
          <iframe
            ref={(el) => (frame = el)}
            class={SalesSel.receiptFrame}
            title={t("pos.receipt.title")}
            sandbox="allow-modals allow-same-origin"
            srcdoc={s.html}
          />
        </Show>
        <div class={Sel.formActions}>
          <Button disabled={!s.html} onClick={() => frame?.contentWindow?.print()}>
            {t("pos.receipt.print")}
          </Button>
          <Button variant="primary" onClick={() => send.onClose()}>
            {t("pos.receipt.newSale")}
          </Button>
        </div>
      </div>
    </DialogFrame>
  )
}

export function PosReceiptView(props: ViewProps): Element {
  return <PosReceiptScreen {...bridge.bindView(props, PosReceiptEmitter)} />
}

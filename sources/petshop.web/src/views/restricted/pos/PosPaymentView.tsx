// The payment of the cart, in a dialog: the method, the installments on credit, the cash received and its change;
// while the issuer authorizes, its wait and how far it got.
import { Show, createEffect, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  PosPaymentEmitter,
  type PosPaymentState,
} from "@root/generated/contract/presenter/restricted/pos/payment/PosPaymentScope"
import { Button, DialogFrame, RadioGroup, Select, TextField } from "@root/components/ui"
import { formatMoney } from "@root/format"
import { t, tm } from "@root/i18n"
import { methodLabel } from "../sales/labels"
import { centsOf } from "./money"
import Sel from "./pos-sel"

export type PosPaymentEvents = Pick<PosPaymentEmitter, "onMethod" | "onInstallments" | "onSyncReceived" | "onConfirm" | "onClose">

/** What the issuer's window says at each stretch of the wait. */
export function authStatus(progress: number): string {
  if (progress < 0.35) return t("pos.payment.connecting")
  if (progress < 0.75) return t("pos.payment.waiting")
  return t("pos.payment.confirming")
}

export function PosPaymentScreen(props: { scope: PosPaymentState; send: PosPaymentEvents }): Element {
  const s = props.scope
  const send = props.send
  // the cash received is the view's while the user types it; what the presentation keeps comes back into it
  const [received, setReceived] = createSignal(s.received ?? "")
  createEffect(
    () => s.received ?? "",
    (value) => {
      setReceived(value)
    },
  )
  const total = () => s.total ?? 0
  const change = () => {
    const cents = centsOf(received())
    if (cents === undefined) return ""
    return cents < total()
      ? t("pos.payment.missing", { amount: formatMoney(total() - cents) })
      : t("pos.payment.change", { amount: formatMoney(cents - total()) })
  }
  const summary = () =>
    [
      s.sale ? t("pos.saleNumber", { id: String(s.sale) }) : "",
      t("pos.items", { count: String(s.itemCount ?? 0) }),
      s.customerName ? t("pos.customer", { name: s.customerName }) : "",
    ]
      .filter(Boolean)
      .join(" · ")
  const installments = () =>
    Array.from({ length: s.maxInstallments ?? 1 }, (_, index) => {
      const n = index + 1
      return {
        value: String(n),
        label:
          n === 1
            ? t("pos.payment.upFront", { total: formatMoney(total()) })
            : t("pos.payment.installment", { count: String(n), amount: formatMoney(Math.round(total() / n)) }),
      }
    })
  const card = () => s.method === "CREDIT" || s.method === "DEBIT"
  return (
    <DialogFrame title={t("pos.payment.title")} size="md" onClose={() => send.onClose()}>
      <Show
        when={!s.authorizing}
        fallback={
          <div class={[Sel.flexCol, Sel.gap12, Sel.auth]} role="status" aria-live="polite">
            <strong>
              {card()
                ? t("pos.payment.authCard", { amount: formatMoney(total()) })
                : t("pos.payment.authOther", { amount: formatMoney(total()) })}
            </strong>
            <progress class={Sel.progress} max={1} value={s.progress ?? 0} />
            <span class={Sel.textSecondary}>{authStatus(s.progress ?? 0)}</span>
          </div>
        }
      >
        <div class={[Sel.flexCol, Sel.gap12]}>
          <Show when={s.error}>
            <p class={Sel.formError} role="alert">
              {tm(s.error)}
            </p>
          </Show>
          <div class={[Sel.flexItemsCenter, Sel.gap8]}>
            <span class={Sel.textSecondary}>{s.loading ? t("pos.payment.loading") : summary()}</span>
            <div class={Sel.flex1} />
            <strong class={Sel.payTotal}>{formatMoney(total())}</strong>
          </div>
          <RadioGroup
            class={Sel.methods}
            label={t("pos.payment.method")}
            options={(s.methods ?? []).map((method) => ({ value: method, label: methodLabel(method) }))}
            value={s.method ?? ""}
            onChange={(value) => send.onMethod(value)}
            disabled={s.loading}
          />
          <Show when={s.method === "CREDIT"}>
            <Select
              label={t("pos.payment.installments")}
              options={installments()}
              value={String(s.installments ?? 1)}
              onChange={(value) => send.onInstallments(Number(value))}
            />
          </Show>
          <Show when={s.method === "CASH"}>
            <TextField
              label={t("pos.payment.received")}
              value={received()}
              onInput={(value) => {
                setReceived(value)
                send.onSyncReceived(value)
              }}
              placeholder={t("pos.payment.receivedPlaceholder")}
              description={change()}
              autofocus
              onEnter={() => s.canConfirm && send.onConfirm()}
            />
          </Show>
          <Show when={s.blocker}>
            <p class={Sel.textSecondary}>{tm(s.blocker)}</p>
          </Show>
          <div class={Sel.formActions}>
            <Button onClick={() => send.onClose()}>{t("pos.payment.back")}</Button>
            <Button variant="primary" disabled={!s.canConfirm} onClick={() => send.onConfirm()}>
              {t("pos.payment.confirm")}
            </Button>
          </div>
        </div>
      </Show>
    </DialogFrame>
  )
}

export function PosPaymentView(props: ViewProps): Element {
  return <PosPaymentScreen {...bridge.bindView(props, PosPaymentEmitter)} />
}

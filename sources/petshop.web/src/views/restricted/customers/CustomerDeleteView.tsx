// The confirmation of a customer's deletion, a dialog over the record; a refusal (visits or purchases on record) stays
// in it.
import { Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  CustomerDeleteEmitter,
  type CustomerDeleteState,
} from "@root/generated/contract/presenter/restricted/customers/detail/delete/CustomerDeleteScope"
import { Button, DialogFrame } from "@root/components/ui"
import { t, tm } from "@root/i18n"

export type CustomerDeleteEvents = Pick<CustomerDeleteEmitter, "onConfirm" | "onClose">

export function CustomerDeleteScreen(props: { scope: CustomerDeleteState; send: CustomerDeleteEvents }): Element {
  const s = props.scope
  const send = props.send
  return (
    <DialogFrame
      title={t("customers.delete.title")}
      size="sm"
      role="alertdialog"
      onClose={() => send.onClose()}
      footer={
        <div class="form-actions">
          <Button onClick={() => send.onClose()}>{t("common.cancel")}</Button>
          <Button variant="danger" disabled={!s.allowed} onClick={() => send.onConfirm()}>
            {t("customers.delete.confirm")}
          </Button>
        </div>
      }
    >
      <div class="stack">
        <Show when={s.allowed} fallback={<p class="muted">{t("customers.delete.notAllowed")}</p>}>
          <p>{s.question ? tm(s.question) : t("customers.loading")}</p>
        </Show>
        <Show when={s.error}>
          <p class="form-error" role="alert">
            {tm(s.error?.message)}
          </p>
        </Show>
      </div>
    </DialogFrame>
  )
}

export function CustomerDeleteView(props: ViewProps): Element {
  return <CustomerDeleteScreen {...bridge.bindView(props, CustomerDeleteEmitter)} />
}

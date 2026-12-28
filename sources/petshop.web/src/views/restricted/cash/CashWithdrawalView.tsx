// A withdrawal or a top-up of today's register, in a dialog: the kind, the amount (up to the drawer, for a
// withdrawal), what the drawer holds after it, and the note.
import { Show, createEffect, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  CashWithdrawalEmitter,
  type CashWithdrawalState,
} from "@root/generated/contract/presenter/restricted/cash/withdrawal/CashWithdrawalScope"
import { Button, DialogFrame, RadioGroup, TextField } from "@root/components/ui"
import { formatMoney } from "@root/format"
import { t, tm } from "@root/i18n"
import Sel from "./cash-sel"

export type CashWithdrawalEvents = Pick<CashWithdrawalEmitter, "onKind" | "onSyncAmount" | "onSyncNote" | "onSave" | "onClose">

/** The longest note. */
const MAX_NOTE = 200

export function CashWithdrawalScreen(props: { scope: CashWithdrawalState; send: CashWithdrawalEvents }): Element {
  const s = props.scope
  const send = props.send
  const [amount, setAmount] = createSignal(s.amount ?? "")
  const [note, setNote] = createSignal(s.note ?? "")
  createEffect(
    () => s.note ?? "",
    (value) => {
      setNote(value)
    },
  )
  return (
    <DialogFrame title={t("cash.withdrawal.title")} size="sm" onClose={() => send.onClose()}>
      <div class={[Sel.flexCol, Sel.gap12]}>
        <Show when={s.error}>
          <p class={Sel.formError} role="alert">
            {tm(s.error)}
          </p>
        </Show>
        <RadioGroup
          label={t("cash.withdrawal.kind")}
          options={[
            { value: "WITHDRAWAL", label: t("cash.withdrawal.kindWithdrawal") },
            { value: "TOP_UP", label: t("cash.withdrawal.kindSupply") },
          ]}
          value={s.kind ?? "WITHDRAWAL"}
          onChange={(value) => send.onKind(value)}
        />
        <p class={Sel.textSecondary}>
          {s.drawer === null || s.drawer === undefined
            ? t("cash.withdrawal.noRegister")
            : t("cash.withdrawal.drawer", { amount: formatMoney(s.drawer) })}
        </p>
        <TextField
          label={t("cash.withdrawal.amount")}
          value={amount()}
          onInput={(value) => {
            setAmount(value)
            send.onSyncAmount(value)
          }}
          placeholder={t("cash.withdrawal.amountPlaceholder")}
          error={s.amountError ? tm(s.amountError) : undefined}
          description={s.after === null || s.after === undefined ? "" : t("cash.withdrawal.after", { amount: formatMoney(s.after) })}
          autofocus
        />
        <TextField
          label={t("cash.withdrawal.note")}
          multiline
          value={note()}
          onInput={(value) => {
            setNote(value)
            send.onSyncNote(value)
          }}
          description={`${note().length}/${MAX_NOTE}`}
        />
        <div class={Sel.formActions}>
          <Button onClick={() => send.onClose()}>{t("common.cancel")}</Button>
          <Button variant="primary" disabled={!s.canSave} onClick={() => send.onSave()}>
            {t("cash.withdrawal.save")}
          </Button>
        </div>
      </div>
    </DialogFrame>
  )
}

export function CashWithdrawalView(props: ViewProps): Element {
  return <CashWithdrawalScreen {...bridge.bindView(props, CashWithdrawalEmitter)} />
}

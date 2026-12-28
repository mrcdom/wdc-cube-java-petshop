// A movement of a product's stock, in a dialog: the product (picked here when none came), the kind, the quantity
// and what the stock becomes, and the product's last movements at the unit.
import { For, Show, createEffect, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  StockMovementEmitter,
  type StockMovementState,
} from "@root/generated/contract/presenter/restricted/stock/movement/StockMovementScope"
import { Button, DialogFrame, RadioGroup, TextField } from "@root/components/ui"
import { formatDateTime } from "@root/format"
import { t, tm } from "@root/i18n"
import { type Draw, drawView } from "../../draw"
import { kindLabel, quantity, signed } from "./labels"
import Sel from "./stock-sel"

export type StockMovementEvents = Pick<StockMovementEmitter, "onKind" | "onSyncQuantity" | "onChangeProduct" | "onSave" | "onClose">

export function StockMovementScreen(props: { scope: StockMovementState; send: StockMovementEvents; draw: Draw }): Element {
  const s = props.scope
  const send = props.send
  const [amount, setAmount] = createSignal(s.quantity ?? "")
  createEffect(
    () => s.quantity ?? "",
    (value) => {
      setAmount(value)
    },
  )
  const adjustment = () => s.kind === "ADJUSTMENT"
  const result = () =>
    s.after === undefined || s.after === null
      ? t("stock.movement.inStock", { qty: quantity(s.current) })
      : `${quantity(s.current)} → ${quantity(s.after)}`
  return (
    <DialogFrame title={t("stock.movement.title")} size="md" onClose={() => send.onClose()}>
      <div class={[Sel.flexCol, Sel.gap12]}>
        <Show when={s.failure}>
          <p class={Sel.formError} role="alert">
            {tm(s.failure)}
          </p>
        </Show>
        <Show when={s.product !== undefined && s.product !== null} fallback={props.draw(s.pickerViewId)}>
          <div class={[Sel.flexItemsCenter, Sel.gap8]}>
            <div class={[Sel.flexCol, Sel.gap12, Sel.productText]}>
              <strong>{s.loading ? t("stock.movement.loading") : s.productName}</strong>
              <span class={Sel.textSecondary}>
                {s.sku} · {s.unitName} · {t("stock.movement.minimum", { qty: quantity(s.minimum) })}
              </span>
            </div>
            <div class={Sel.flex1} />
            <Button size="sm" variant="ghost" onClick={() => send.onChangeProduct()}>
              {t("stock.movement.changeProduct")}
            </Button>
          </div>
        </Show>
        <RadioGroup
          label={t("stock.movement.kind")}
          options={(s.kinds ?? []).map((kind) => ({ value: kind, label: kindLabel(kind) }))}
          value={s.kind ?? "IN"}
          onChange={(value) => send.onKind(value)}
        />
        <TextField
          label={adjustment() ? t("stock.movement.diffCaption") : t("stock.movement.quantityCaption")}
          value={amount()}
          onInput={(value) => {
            setAmount(value)
            send.onSyncQuantity(value)
          }}
          error={s.quantityError ? tm(s.quantityError) : undefined}
          description={result()}
          onEnter={() => s.canSave && send.onSave()}
        />
        <Show when={(s.recent ?? []).length}>
          <div>
            <div class={Sel.fieldLabel}>{t("stock.movement.recent")}</div>
            <ul class={Sel.recent}>
              <For each={s.recent ?? []}>
                {(movement) => (
                  <li>
                    <span class={Sel.textSecondary}>{formatDateTime(movement.at)}</span>
                    <span>{kindLabel(movement.kind)}</span>
                    <strong class={(movement.quantity ?? 0) < 0 ? Sel.statusOutOfStock : Sel.statusOk}>{signed(movement.quantity ?? 0)}</strong>
                  </li>
                )}
              </For>
            </ul>
          </div>
        </Show>
        <div class={Sel.formActions}>
          <Button onClick={() => send.onClose()}>{t("common.cancel")}</Button>
          <Button variant="primary" disabled={!s.canSave} onClick={() => send.onSave()}>
            {t("stock.movement.save")}
          </Button>
        </div>
      </div>
    </DialogFrame>
  )
}

export function StockMovementView(props: ViewProps): Element {
  return <StockMovementScreen {...bridge.bindView(props, StockMovementEmitter)} draw={drawView} />
}

// A purchase order, in a dialog over the supplier's record: the items (the picker offers the supplier's products), the
// quantities while it is a draft, the total, and the steps forward (save, send, receive).
import { Show, createEffect, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  SupplierOrderEmitter,
  type SupplierOrderState,
} from "@root/generated/contract/presenter/restricted/suppliers/detail/order/SupplierOrderScope"
import type { ItemLine } from "@root/generated/contract/presenter/restricted/suppliers/detail/order/ItemLine"
import { Badge, Button, DataGrid, DialogFrame, TextField, type GridColumn } from "@root/components/ui"
import { formatDate, formatMoney } from "@root/format"
import { t, tm } from "@root/i18n"
import { type Draw, drawView } from "../../draw"
import { ORDER_TONES, orderNumber, orderStatusLabel } from "./labels"
import Sel from "./suppliers-sel"

export type SupplierOrderEvents = Pick<
  SupplierOrderEmitter,
  "onSyncQuantity" | "onAddItem" | "onSetQuantity" | "onRemoveItem" | "onSave" | "onSend" | "onReceive" | "onClose"
>

export function SupplierOrderScreen(props: { scope: SupplierOrderState; send: SupplierOrderEvents; draw: Draw }): Element {
  const s = props.scope
  const send = props.send
  // the quantity is the view's while the user types it; what the presentation keeps comes back into it
  const [quantity, setQuantity] = createSignal(s.quantity ?? "")
  createEffect(
    () => s.quantity ?? "",
    (value) => {
      setQuantity(value)
    },
  )
  const isNew = () => s.order === undefined || s.order === null
  const items = () => s.items ?? []
  const units = () => items().reduce((sum, item) => sum + (item.quantity ?? 0), 0)
  const total = () => items().reduce((sum, item) => sum + (item.quantity ?? 0) * (item.cost ?? 0), 0)
  const columns = (): GridColumn<ItemLine>[] => [
    { id: "sku", header: t("suppliers.order.colSku"), width: "110px", cell: (i) => i.sku },
    { id: "name", header: t("suppliers.order.colProduct"), width: "minmax(200px, 3fr)", cell: (i) => <span>{i.productName}</span> },
    {
      id: "qty",
      header: t("suppliers.order.colQty"),
      align: "right",
      width: "110px",
      cell: (i) => (
        <Show when={s.editable} fallback={i.quantity}>
          <input
            class={[Sel.input, Sel.qtyInput]}
            type="number"
            min="0"
            aria-label={t("suppliers.order.quantityOf", { name: i.productName ?? "" })}
            value={i.quantity}
            onChange={(event) => send.onSetQuantity(i.productId ?? 0, Number(event.currentTarget.value))}
          />
        </Show>
      ),
    },
    { id: "cost", header: t("suppliers.order.colCost"), align: "right", width: "110px", cell: (i) => formatMoney(i.cost) },
    {
      id: "remove",
      header: "",
      width: "48px",
      cell: (i) => (
        <Show when={s.editable}>
          <button
            type="button"
            class={Sel.iconBtn}
            aria-label={t("suppliers.order.remove", { name: i.productName ?? "" })}
            onClick={() => send.onRemoveItem(i.productId ?? 0)}
          >
            ✕
          </button>
        </Show>
      ),
    },
  ]
  return (
    <DialogFrame
      title={s.supplierName ? t("suppliers.order.titleOf", { name: s.supplierName }) : t("suppliers.order.title")}
      size="lg"
      onClose={() => send.onClose()}
    >
      <div class={[Sel.flexCol, Sel.gap12]}>
        <div class={[Sel.flexItemsCenter, Sel.gap8]}>
          <strong>{isNew() ? t("suppliers.order.newOrder") : orderNumber(s.order)}</strong>
          <Badge tone={ORDER_TONES[s.status ?? ""] ?? "neutral"}>
            {isNew() ? t("suppliers.order.unsavedDraft") : orderStatusLabel(s.status)}
          </Badge>
          <span class={Sel.textSecondary}>{[s.supplierName, s.unitName, formatDate(s.createdAt)].filter(Boolean).join(" · ")}</span>
        </div>
        <Show when={s.editable}>
          <div class={Sel.orderAdd}>
            <div class={Sel.orderAddPicker}>{props.draw(s.pickerViewId)}</div>
            <TextField
              class={Sel.orderAddQty}
              label={t("suppliers.order.quantity")}
              value={quantity()}
              onInput={(value) => {
                setQuantity(value)
                send.onSyncQuantity(value)
              }}
              onEnter={() => s.canAdd && send.onAddItem()}
            />
            <Button variant="secondary" disabled={!s.canAdd} onClick={() => send.onAddItem()}>
              {t("suppliers.order.add")}
            </Button>
          </div>
        </Show>
        <DataGrid
          class={Sel.orderGrid}
          ariaLabel={t("suppliers.order.itemsGrid")}
          columns={columns()}
          rows={items()}
          rowKey={(item) => item.productId ?? 0}
          loading={s.loading}
          empty={t("suppliers.order.noItems")}
        />
        <Show when={s.notice}>
          <p class={Sel.notice} role="status">
            {tm(s.notice)}
          </p>
        </Show>
        <div class={Sel.formActions}>
          <span class={Sel.orderTotal}>
            {t("suppliers.order.units", { count: String(units()) })} · {formatMoney(total())}
          </span>
          <div class={Sel.flex1} />
          <Button onClick={() => send.onClose()}>{t("suppliers.order.close")}</Button>
          <Show when={s.status === "DRAFT"}>
            <Button disabled={!s.canSave} onClick={() => send.onSave()}>
              {t("suppliers.order.saveDraft")}
            </Button>
            <Button variant="primary" disabled={!s.canSend} onClick={() => send.onSend()}>
              {t("suppliers.order.send")}
            </Button>
          </Show>
          <Show when={s.canReceive}>
            <Button variant="primary" onClick={() => send.onReceive()}>
              {t("suppliers.order.receive")}
            </Button>
          </Show>
        </div>
      </div>
    </DialogFrame>
  )
}

export function SupplierOrderView(props: ViewProps): Element {
  return <SupplierOrderScreen {...bridge.bindView(props, SupplierOrderEmitter)} draw={drawView} />
}

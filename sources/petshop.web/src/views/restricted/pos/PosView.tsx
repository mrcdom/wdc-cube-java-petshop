// The point of sale: the search (products and counter services, sent once the typing rests; Enter adds the first), the
// sizes the services are priced at, the services' shortcuts, and the cart with its customer (a component), its items
// edited in the grid, its totals, the discard and the payment.
import { For, Show, createEffect, createSignal, onCleanup, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { PosEmitter, type PosState } from "@root/generated/contract/presenter/restricted/pos/PosScope"
import type { Hit } from "@root/generated/contract/presenter/restricted/pos/Hit"
import type { Line } from "@root/generated/contract/presenter/restricted/pos/Line"
import { Button, Card, DataGrid, Icon, PageHeader, RadioGroup, TextField, type GridColumn } from "@root/components/ui"
import { formatMoney } from "@root/format"
import { t, tm } from "@root/i18n"
import { type Draw, drawView } from "../../draw"
import { kindLabel } from "../sales/labels"
import { CellNumber } from "./CellNumber"
import Sel from "./pos-sel"
import { AnimalSize } from "@root/generated/contract/br/com/wdc/petshop/api/pet/AnimalSize"

export type PosEvents = Pick<
  PosEmitter,
  | "onSearch"
  | "onAddHit"
  | "onAddFirst"
  | "onAddShortcut"
  | "onSize"
  | "onEditLine"
  | "onRemoveLine"
  | "onDiscard"
  | "onCheckout"
  | "onRetry"
>

/** How long the typing rests before the search goes. */
export const SEARCH_DELAY = 250

const SIZES = Object.values(AnimalSize)

/** What a hit says under its name: a product's SKU and category, a service's minutes and size. */
export function hitDetail(hit: Hit, size: string): string {
  return hit.kind === "SERVICE"
    ? t("pos.serviceDetail", { minutes: String(hit.minutes ?? 0), size })
    : [hit.sku, hit.category].filter(Boolean).join(" · ")
}

function HitRow(props: { hit: Hit; size: string; disabled: boolean; onAdd: () => void }): Element {
  const stock = () =>
    props.hit.kind === "PRODUCT"
      ? (props.hit.stock ?? 0) > 0
        ? t("pos.inStock", { count: String(props.hit.stock) })
        : t("pos.noStock")
      : ""
  return (
    <li class={[Sel.hit, !props.hit.available && Sel.hitOff]}>
      <div class={Sel.hitText}>
        <strong>{props.hit.name}</strong>
        <span class={Sel.textSecondary}>{hitDetail(props.hit, props.size)}</span>
      </div>
      <Show when={stock()}>
        <span class={[Sel.hitStock, !props.hit.available && Sel.hitOut]}>{stock()}</span>
      </Show>
      <span class={Sel.hitPrice}>{formatMoney(props.hit.price)}</span>
      <Button size="sm" disabled={props.disabled || !props.hit.available} onClick={props.onAdd}>
        {t("pos.add")}
      </Button>
    </li>
  )
}

export function PosScreen(props: { scope: PosState; send: PosEvents; draw: Draw }): Element {
  const s = props.scope
  const send = props.send
  // the search box is the view's while the user types; the presentation's text comes back into it
  const [text, setText] = createSignal("")
  createEffect(
    () => s.searched ?? "",
    (searched) => {
      if (!searched) return
      setText((current) => (current.trim() === searched ? current : searched))
    },
  )
  let searchBox: HTMLDivElement | undefined
  let timer: ReturnType<typeof setTimeout> | undefined
  const onKey = (event: KeyboardEvent) => {
    if (event.key === "F2") {
      event.preventDefault()
      searchBox?.querySelector("input")?.focus()
    }
  }
  window.addEventListener("keydown", onKey)
  onCleanup(() => {
    window.removeEventListener("keydown", onKey)
    clearTimeout(timer)
  })
  const onType = (value: string) => {
    setText(value)
    clearTimeout(timer)
    timer = setTimeout(() => send.onSearch(value), SEARCH_DELAY)
  }
  const lines = () => s.lines ?? []
  const items = () => lines().reduce((sum, line) => sum + (line.quantity ?? 0), 0)
  const gross = () => lines().reduce((sum, line) => sum + (line.price ?? 0) * (line.quantity ?? 0), 0)
  const discounts = () => lines().reduce((sum, line) => sum + (line.discount ?? 0), 0)
  const size = () => s.size ?? "M"
  const columns = (): GridColumn<Line>[] => [
    { id: "name", header: t("pos.col.item"), width: "minmax(140px, 3fr)", cell: (l) => <span>{l.name}</span> },
    { id: "kind", header: t("pos.col.kind"), width: "80px", cell: (l) => kindLabel(l.kind) },
    {
      id: "qty",
      header: t("pos.col.qty"),
      align: "right",
      width: "76px",
      cell: (l) => (
        <CellNumber
          value={l.quantity ?? 1}
          min={1}
          step={1}
          label={t("pos.quantityOf", { name: l.name ?? "" })}
          onCommit={(quantity) => send.onEditLine(l.key ?? "", Math.trunc(quantity), l.discount ?? 0)}
        />
      ),
    },
    { id: "price", header: t("pos.col.price"), align: "right", width: "92px", cell: (l) => formatMoney(l.price) },
    {
      id: "discount",
      header: t("pos.col.discount"),
      align: "right",
      width: "100px",
      cell: (l) => (
        <CellNumber
          value={(l.discount ?? 0) / 100}
          min={0}
          step={0.01}
          label={t("pos.discountOf", { name: l.name ?? "" })}
          onCommit={(reais) => send.onEditLine(l.key ?? "", l.quantity ?? 1, Math.round(reais * 100))}
        />
      ),
    },
    {
      id: "subtotal",
      header: t("pos.col.subtotal"),
      align: "right",
      width: "100px",
      cell: (l) => <strong>{formatMoney(l.subtotal)}</strong>,
    },
    {
      id: "remove",
      header: "",
      align: "center",
      width: "40px",
      cell: (l) => (
        <button
          type="button"
          class={Sel.iconBtn}
          aria-label={t("pos.removeOf", { name: l.name ?? "" })}
          disabled={s.busy}
          onClick={() => send.onRemoveLine(l.key ?? "")}
        >
          <Icon name="trash" size={16} />
        </button>
      ),
    },
  ]
  return (
    <div>
      <PageHeader title={t("sections.pos")} subtitle={s.sale ? t("pos.saleNumber", { id: String(s.sale) }) : t("pos.newSale")} />
      <Show when={s.notice}>
        <p class={Sel.notice} role="status">
          {tm(s.notice)}
        </p>
      </Show>
      <Show when={s.error}>
        <p class={Sel.formError} role="alert">
          {tm(s.error?.message)}{" "}
          <Button size="sm" onClick={() => send.onRetry()}>
            {t("pos.retry")}
          </Button>
        </p>
      </Show>
      <div class={Sel.layout}>
        <div class={[Sel.flexCol, Sel.gap12]}>
          <Card title={t("pos.itemsCard")}>
            <div class={[Sel.flexCol, Sel.gap12]}>
              <div class={[Sel.flexItemsCenter, Sel.gap8, Sel.searchRow]}>
                <div ref={(el) => (searchBox = el)} class={Sel.search}>
                  <TextField
                    type="search"
                    label={t("pos.searchLabel")}
                    placeholder={t("pos.searchPlaceholder")}
                    value={text()}
                    onInput={onType}
                    onEnter={() => {
                      clearTimeout(timer)
                      send.onAddFirst(text())
                    }}
                    autofocus
                  />
                </div>
                <RadioGroup
                  label={t("pos.size")}
                  options={SIZES.map((each) => ({ value: each, label: each }))}
                  value={size()}
                  onChange={(value) => send.onSize(value)}
                />
              </div>
              <Show when={text().trim()}>
                <ul class={Sel.results} aria-busy={s.searching ? "true" : "false"}>
                  <Show when={!s.searching && (s.results ?? []).length === 0 && s.searched === text().trim()}>
                    <li class={[Sel.textSecondary, Sel.resultsNone]}>{t("pos.nothingFound")}</li>
                  </Show>
                  <For each={s.results ?? []}>
                    {(hit) => <HitRow hit={hit} size={size()} disabled={!!s.busy} onAdd={() => send.onAddHit(hit.key ?? "")} />}
                  </For>
                </ul>
              </Show>
            </div>
          </Card>
          <Card title={t("pos.shortcuts")}>
            <div class={Sel.shortcuts}>
              <For each={s.shortcuts ?? []}>
                {(shortcut) => (
                  <button
                    type="button"
                    class={Sel.shortcut}
                    style={{ "--svc": shortcut.color ?? "" }}
                    disabled={s.busy}
                    onClick={() => send.onAddShortcut(shortcut.refId ?? 0)}
                  >
                    <Icon name="paw" size={18} />
                    <span class={Sel.shortcutName}>{shortcut.name}</span>
                    <span class={Sel.shortcutPrice}>{formatMoney(shortcut.price)}</span>
                  </button>
                )}
              </For>
            </div>
          </Card>
        </div>
        <Card
         
          title={t("pos.cart")}
          actions={<span class={Sel.textSecondary}>{items() === 0 ? t("pos.emptyCart") : t("pos.items", { count: String(items()) })}</span>}
        >
          <div class={[Sel.flexCol, Sel.gap12]}>
            <div>{props.draw(s.customerPickerViewId)}</div>
            <DataGrid
              class={Sel.cartGrid}
              ariaLabel={t("pos.cart")}
              rowKey={(line) => line.key ?? ""}
              columns={columns()}
              rows={lines()}
              loading={s.loading || s.busy}
              empty={t("pos.cartEmpty")}
            />
            <dl class={Sel.totals}>
              <dt>{t("pos.gross")}</dt>
              <dd>{formatMoney(gross())}</dd>
              <dt>{t("pos.discounts")}</dt>
              <dd class={discounts() ? Sel.discount : undefined}>
                {discounts() ? `− ${formatMoney(discounts())}` : formatMoney(0)}
              </dd>
              <dt class={Sel.total}>{t("pos.total")}</dt>
              <dd class={Sel.total}>{formatMoney(s.total)}</dd>
            </dl>
            <div class={Sel.formActions}>
              <Button variant="danger" disabled={!s.sale || s.busy} onClick={() => send.onDiscard()}>
                {t("pos.discard")}
              </Button>
              <Button variant="primary" disabled={!s.canCheckout} onClick={() => send.onCheckout()}>
                {t("pos.checkout")}
              </Button>
            </div>
          </div>
        </Card>
      </div>
    </div>
  )
}

export function PosView(props: ViewProps): Element {
  return <PosScreen {...bridge.bindView(props, PosEmitter)} draw={drawView} />
}

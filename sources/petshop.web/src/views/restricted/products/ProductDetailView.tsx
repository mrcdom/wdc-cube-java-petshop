// A product's record: its heading, the tabs (its data, its stock at each store), the form with what is wrong with it,
// and its doors (back, move its stock, delete, which the presentation confirms).
import { Show, createEffect, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { ProductDetailEmitter, type ProductDetailState } from "@root/generated/contract/presenter/restricted/products/detail/ProductDetailScope"
import type { Level } from "@root/generated/contract/presenter/restricted/products/detail/Level"
import { Badge, Button, Checkbox, DataGrid, Select, TabBar, TextField, type GridColumn, type Tone } from "@root/components/ui"
import { formatDate, formatNumber } from "@root/format"
import { LANGUAGE, type MessageKey, segmentOf, t, tm } from "@root/i18n"
import { stockStatusLabel } from "./labels"
import Sel from "./products-sel"
import { ProductDetailTab } from "@root/generated/contract/presenter/restricted/products/detail/ProductDetailTab"

export type ProductDetailEvents = Pick<
  ProductDetailEmitter,
  | "onSyncName"
  | "onSyncEan"
  | "onSyncPrice"
  | "onSyncCost"
  | "onSyncTags"
  | "onActive"
  | "onCategory"
  | "onSupplier"
  | "onTab"
  | "onSave"
  | "onDiscard"
  | "onDelete"
  | "onBack"
  | "onMoveStock"
>

const STOCK_TONES: Record<string, Tone> = { OK: "ok", LOW: "warn", OUT_OF_STOCK: "danger" }

const percent = new Intl.NumberFormat(LANGUAGE, { style: "percent", minimumFractionDigits: 1, maximumFractionDigits: 1 })

/** The margin, in hundredths of a percent, as it reads: "59.8%"; none: "—". */
export const marginLabel = (margin: number | undefined | null) => (margin === undefined || margin === null ? "—" : percent.format(margin / 10000))

const levelColumns = (): GridColumn<Level>[] => [
  { id: "unit", header: t("products.col.unit"), width: "minmax(160px, 2fr)", cell: (l) => <span>{l.unitName}</span> },
  { id: "qty", header: t("products.col.quantity"), align: "right", width: "110px", cell: (l) => formatNumber(l.quantity) },
  { id: "min", header: t("products.col.minimum"), align: "right", width: "100px", cell: (l) => formatNumber(l.minimum) },
  {
    id: "status",
    header: t("products.col.status"),
    width: "110px",
    cell: (l) => <Badge tone={STOCK_TONES[l.status ?? ""] ?? "neutral"}>{stockStatusLabel(l.status)}</Badge>,
  },
  { id: "batch", header: t("products.col.batch"), width: "110px", cell: (l) => l.batch || "—" },
  { id: "expires", header: t("products.col.expires"), width: "110px", cell: (l) => (l.expires ? formatDate(l.expires) : "—") },
]

export function ProductDetailScreen(props: { scope: ProductDetailState; send: ProductDetailEvents }): Element {
  const s = props.scope
  const send = props.send
  // what the user types is the view's; what the presentation sets (a discard, a save) comes back into it
  const field = (read: () => string | undefined) => {
    const [value, setValue] = createSignal(read() ?? "")
    createEffect(
      () => read() ?? "",
      (next) => {
        setValue(next)
      },
    )
    return [value, setValue] as const
  }
  const [name, setName] = field(() => s.name)
  const [ean, setEan] = field(() => s.ean)
  const [price, setPrice] = field(() => s.price)
  const [cost, setCost] = field(() => s.cost)
  const [tags, setTags] = field(() => s.tags)
  const isNew = () => s.product === undefined || s.product === null
  const heading = () => (isNew() ? t("products.detail.newProduct") : s.title || t("products.detail.product"))
  const subtitle = () =>
    [
      s.sku,
      (s.categoryPath ?? []).join(" › "),
      isNew() ? "" : t("products.detail.stockSummary", { qty: formatNumber(s.stockTotal), status: stockStatusLabel(s.stockStatus) }),
    ]
      .filter(Boolean)
      .join(" · ")
  const choices = (options: readonly { id?: number; label?: string }[] | undefined) =>
    (options ?? []).map((option) => ({ value: String(option.id), label: option.label ?? "" }))
  const canSave = () => !!s.canWrite && !s.loading && (!!s.dirty || isNew())
  return (
    <div class={[Sel.flexCol, Sel.gap12]}>
      <header class={Sel.head}>
        <div class={Sel.headText}>
          <h1 class={Sel.pageTitle}>{heading()}</h1>
          <p class={Sel.pageSubtitle}>{subtitle()}</p>
          <div class={[Sel.flexItemsCenter, Sel.gap8]}>
            <Show when={!isNew()}>{s.active ? <Badge tone="ok">{t("products.active")}</Badge> : <Badge>{t("products.inactive")}</Badge>}</Show>
          </div>
        </div>
        <div class={Sel.flex1} />
        <div class={Sel.pageActions}>
          <Button icon="chevron-left" onClick={() => send.onBack()}>
            {t("products.detail.back")}
          </Button>
          <Show when={!isNew()}>
            <Button onClick={() => send.onMoveStock()}>{t("products.detail.moveStock")}</Button>
            <Show when={s.canWrite}>
              <Button variant="danger" onClick={() => send.onDelete()}>
                {t("products.detail.delete")}
              </Button>
            </Show>
          </Show>
        </div>
      </header>

      <Show when={s.error}>
        <p class={Sel.formError} role="alert">
          {tm(s.error?.message)}
        </p>
      </Show>
      <Show when={s.notice}>
        <p class={Sel.notice} role="status">
          {tm(s.notice)}
        </p>
      </Show>

      <Show when={!isNew()}>
        <TabBar
          ariaLabel={t("products.detail.sections")}
          tabs={Object.values(ProductDetailTab).map((tab) => ({ value: tab, label: t(`products.detail.tabs.${segmentOf(tab)}` as MessageKey) }))}
          value={s.tab ?? ProductDetailTab.DATA}
          onChange={(value) => send.onTab(value)}
        />
      </Show>

      <Show when={s.tab === ProductDetailTab.DATA || isNew()}>
        <section class={[Sel.card, s.loading && Sel.loading]} aria-busy={s.loading ? "true" : "false"}>
          <div class={Sel.formGrid}>
            <TextField
              class={Sel.formSpan8}
              label={t("products.detail.name")}
              value={name()}
              onInput={(value) => {
                setName(value)
                send.onSyncName(value)
              }}
              error={s.nameError ? tm(s.nameError) : undefined}
            />
            <TextField
              class={Sel.formSpan4}
              label={t("products.detail.ean")}
              value={ean()}
              onInput={(value) => {
                setEan(value)
                send.onSyncEan(value)
              }}
              error={s.eanError ? tm(s.eanError) : undefined}
              placeholder={t("products.detail.eanPlaceholder")}
            />
            <Select
              class={Sel.formSpan8}
              label={t("products.detail.category")}
              placeholder={t("products.detail.choose")}
              options={choices(s.categoryOptions)}
              value={s.categoryId === undefined || s.categoryId === null ? "" : String(s.categoryId)}
              onChange={(value) => send.onCategory(Number(value))}
              error={s.categoryError ? tm(s.categoryError) : undefined}
            />
            <Select
              class={Sel.formSpan4}
              label={t("products.detail.supplier")}
              placeholder={t("products.detail.choose")}
              options={choices(s.supplierOptions)}
              value={s.supplierId === undefined || s.supplierId === null ? "" : String(s.supplierId)}
              onChange={(value) => send.onSupplier(Number(value))}
              error={s.supplierError ? tm(s.supplierError) : undefined}
            />
            <TextField
              class={Sel.formSpan3}
              label={t("products.detail.price")}
              value={price()}
              onInput={(value) => {
                setPrice(value)
                send.onSyncPrice(value)
              }}
              error={s.priceError ? tm(s.priceError) : undefined}
              placeholder={t("products.detail.moneyPlaceholder")}
            />
            <TextField
              class={Sel.formSpan3}
              label={t("products.detail.cost")}
              value={cost()}
              onInput={(value) => {
                setCost(value)
                send.onSyncCost(value)
              }}
              error={s.costError ? tm(s.costError) : undefined}
              placeholder={t("products.detail.moneyPlaceholder")}
            />
            <div class={[Sel.field, Sel.formSpan2]}>
              <span class={Sel.fieldLabel}>{t("products.detail.margin")}</span>
              <span class={Sel.margin}>{marginLabel(s.margin)}</span>
            </div>
            <div class={[Sel.field, Sel.formSpan4, Sel.active]}>
              <Checkbox label={t("products.detail.activeCheck")} checked={!!s.active} onChange={(value) => send.onActive(value ? 1 : 0)} />
            </div>
            <TextField
              class={Sel.formSpan12}
              label={t("products.detail.tags")}
              value={tags()}
              onInput={(value) => {
                setTags(value)
                send.onSyncTags(value)
              }}
              description={t("products.detail.tagsHint")}
            />
          </div>
          <Show when={s.canWrite}>
            <div class={[Sel.formActions, Sel.productsFormActions]}>
              <Button disabled={!s.dirty} onClick={() => send.onDiscard()}>
                {t("products.detail.discard")}
              </Button>
              <Button variant="primary" disabled={!canSave()} onClick={() => send.onSave()}>
                {t("products.detail.save")}
              </Button>
            </div>
          </Show>
        </section>
      </Show>

      <Show when={s.tab === ProductDetailTab.STOCK && !isNew()}>
        <DataGrid
          ariaLabel={t("products.detail.levels")}
          columns={levelColumns()}
          rows={s.levels ?? []}
          rowKey={(level) => level.unitId ?? 0}
          loading={s.loading}
          empty={t("products.detail.noLevels")}
        />
      </Show>
    </div>
  )
}

export function ProductDetailView(props: ViewProps): Element {
  return <ProductDetailScreen {...bridge.bindView(props, ProductDetailEmitter)} />
}

// The products' list: the panel (the categories' tree and the tags' cloud with their counts), the search box (a child
// view), the advanced filters (the price range and its quick picks, the stock filter), the filters in force as chips,
// and the grid the server sorts and pages.
import { Collapsible } from "@kobalte/core/collapsible"
import { For, Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { ProductListEmitter, type ProductListState } from "@root/generated/contract/presenter/restricted/products/list/ProductListScope"
import type { Row } from "@root/generated/contract/presenter/restricted/products/list/Row"
import type { TagOption } from "@root/generated/contract/presenter/restricted/products/list/TagOption"
import { Badge, Button, DataGrid, Icon, PageHeader, Pagination, RangeSlider, Select, type GridColumn } from "@root/components/ui"
import { formatMoney, formatNumber } from "@root/format"
import { t, tm } from "@root/i18n"
import { type Draw, drawView } from "../../draw"
import { statusClass } from "../stock/labels"
import { CategoryTree } from "./CategoryTree"
import { priceRangeLabel, stockFilterLabel, stockStatusLabel, tagLabel } from "./labels"
import Sel from "./products-sel"
import { ProductSort } from "@root/generated/contract/br/com/wdc/petshop/api/catalog/ProductSort"

export type ProductListEvents = Pick<
  ProductListEmitter,
  | "onCategory"
  | "onToggleTag"
  | "onPriceRange"
  | "onPriceBucket"
  | "onStock"
  | "onRemoveFilter"
  | "onClearFilters"
  | "onSort"
  | "onPage"
  | "onPageSize"
  | "onOpen"
  | "onNew"
  | "onImport"
  | "onRefresh"
  | "onCategories"
>

/** Every stock filter, among the choices. */
const ALL = "*" as const

/** The filters in force, as chips: the id the presentation removes, and the label. */
export function activeFilters(s: ProductListState): { id: string; label: string }[] {
  const list: { id: string; label: string }[] = []
  if (s.search) list.push({ id: "search", label: `“${s.search}”` })
  if (s.name) list.push({ id: "name", label: t("products.list.nameFilter", { value: s.name }) })
  if (s.sku) list.push({ id: "sku", label: t("products.list.skuFilter", { value: s.sku }) })
  if (s.category !== undefined && s.category !== null) {
    list.push({ id: "category", label: categoryPathOf(s) || t("products.list.categoryFilter", { id: String(s.category) }) })
  }
  for (const tag of s.selectedTags ?? []) list.push({ id: `tag:${tag}`, label: `#${tagLabel(tag)}` })
  if (s.priceMin !== undefined && s.priceMin !== null) {
    list.push({ id: "price", label: t("format.range", { min: formatMoney(s.priceMin), max: formatMoney(s.priceMax ?? 0) }) })
  }
  if (s.stock) list.push({ id: "stock", label: t("products.list.stockFilter", { label: stockFilterLabel(s.stock) }) })
  return list
}

/** The chosen category's path, from the tree's categories. */
function categoryPathOf(s: ProductListState): string {
  const categories = s.categories ?? []
  const names: string[] = []
  let current = categories.find((c) => c.id === s.category)
  for (let guard = 0; current && guard < 10; guard++) {
    names.unshift(current.name ?? "")
    const parentId = current.parentId
    current = parentId === undefined || parentId === null ? undefined : categories.find((c) => c.id === parentId)
  }
  return names.join(" › ")
}

export const columns = (): GridColumn<Row, ProductSort>[] => [
  { id: "sku", sortBy: ProductSort.SKU, header: t("products.col.sku"), width: "100px", cell: (r) => r.sku },
  { id: "name", sortBy: ProductSort.NAME, header: t("products.col.product"), width: "minmax(220px, 3fr)", cell: (r) => <span>{r.name}</span> },
  {
    id: "categoryName", sortBy: ProductSort.CATEGORY_NAME,
    header: t("products.col.category"),
    width: "minmax(140px, 1.5fr)",
    cell: (r) => <span title={(r.categoryPath ?? []).join(" › ")}>{r.categoryName}</span>,
  },
  { id: "supplierName", sortBy: ProductSort.SUPPLIER_NAME, header: t("products.col.supplier"), width: "minmax(140px, 1.3fr)", cell: (r) => <span>{r.supplierName}</span> },
  { id: "price", sortBy: ProductSort.PRICE, header: t("products.col.price"), align: "right", width: "110px", cell: (r) => formatMoney(r.price) },
  {
    id: "stock", sortBy: ProductSort.STOCK,
    header: t("products.col.stock"),
    align: "right",
    width: "100px",
    cell: (r) => (
      <strong class={statusClass(r.stockStatus)} title={stockStatusLabel(r.stockStatus)}>
        {formatNumber(r.stock)}
      </strong>
    ),
  },
  {
    id: "active", sortBy: ProductSort.ACTIVE,
    header: t("products.col.status"),
    width: "100px",
    cell: (r) => (r.active ? <Badge tone="ok">{t("products.active")}</Badge> : <Badge>{t("products.inactive")}</Badge>),
  },
]

export function ProductListScreen(props: { scope: ProductListState; send: ProductListEvents; draw: Draw }): Element {
  const s = props.scope
  const send = props.send
  const tags = () => s.tags ?? []
  const maxTag = () => Math.max(1, ...tags().map((tag) => tag.count ?? 0))
  const floor = () => s.priceFloor ?? 0
  const ceiling = () => s.priceCeiling ?? 60000
  const advanced = () => (s.priceMin !== undefined && s.priceMin !== null) || !!s.stock
  const stockOptions = () => {
    const counts = s.stockCounts ?? []
    const withCount = (label: string, count: number | undefined) =>
      count === undefined ? label : t("products.list.withCount", { label, qty: formatNumber(count) })
    const statuses = counts.filter((c) => c.status !== "ALERT")
    const all = statuses.length ? statuses.reduce((sum, c) => sum + (c.count ?? 0), 0) : undefined
    return [
      { value: ALL, label: withCount(t("products.list.all"), all) },
      ...(s.stockFilters ?? []).map((filter) => ({
        value: filter,
        label: withCount(stockFilterLabel(filter), counts.find((c) => c.status === filter)?.count),
      })),
    ]
  }
  const total = () => t("products.count", { count: String(s.total ?? 0), qty: formatNumber(s.total) })
  return (
    <div class={Sel.treePage}>
      <aside class={Sel.treePageSide}>
        <section class={[Sel.card, Sel.treePageTree]}>
          <h2 class={Sel.cardTitle}>{t("products.list.categories")}</h2>
          <CategoryTree categories={s.categories ?? []} selected={s.category} onSelect={(id) => send.onCategory(id ?? 0)} />
        </section>
        <section class={Sel.card}>
          <h2 class={Sel.cardTitle}>{t("products.list.tags")}</h2>
          <div class={Sel.tagCloud}>
            <For each={tags()} keyed={(tag: TagOption) => tag.tag}>
              {(tag) => (
                <button
                  type="button"
                  class={[Sel.tag, tag().selected && Sel.tagOn, tag().empty && Sel.tagEmpty]}
                  aria-pressed={tag().selected ? "true" : "false"}
                  disabled={!!tag().empty && !tag().selected}
                  style={{ "font-size": `${0.8 + ((tag().count ?? 0) / maxTag()) * 0.55}em` }}
                  title={tag().empty ? t("products.list.tagNone") : t("products.count", { count: String(tag().count ?? 0), qty: formatNumber(tag().count) })}
                  onClick={() => send.onToggleTag(tag().tag ?? "")}
                >
                  #{tagLabel(tag().tag)} <span class={Sel.tagCount}>{formatNumber(tag().count)}</span>
                </button>
              )}
            </For>
          </div>
        </section>
      </aside>

      <div class={[Sel.pageFill, Sel.treePageMain]}>
        <PageHeader
          title={t("products.title")}
          subtitle={`${total()}${s.unitName ? t("products.list.unitStock", { name: s.unitName }) : ""}`}
          actions={
            <>
              <Button onClick={() => send.onCategories()}>{t("products.list.categories")}</Button>
              <Show when={s.canWrite}>
              <Button icon="upload" onClick={() => send.onImport()}>
                {t("products.list.import")}
              </Button>
              <Button variant="primary" onClick={() => send.onNew()}>
                {t("products.list.newProduct")}
              </Button>
              </Show>
            </>
          }
        />
        <div class={Sel.toolbar}>{props.draw(s.searchBoxViewId)}</div>
        <Collapsible class={Sel.advanced} defaultOpen={advanced()}>
          <Collapsible.Trigger class={Sel.advancedTrigger}>
            <Icon name="chevron-right" size={16} />
            {t("products.list.advanced")}
          </Collapsible.Trigger>
          <Collapsible.Content class={Sel.advancedContent}>
            <RangeSlider
              class={Sel.advancedPrice}
              label={t("products.list.price")}
              min={floor()}
              max={ceiling()}
              step={500}
              value={{ min: s.priceMin ?? floor(), max: s.priceMax ?? ceiling() }}
              valueLabel={t("format.range", { min: formatMoney(s.priceMin ?? floor()), max: formatMoney(s.priceMax ?? ceiling()) })}
              format={(cents) => formatMoney(cents)}
              onCommit={(range) => send.onPriceRange(range.min, range.max)}
            />
            <div class={Sel.priceBuckets} role="group" aria-label={t("products.list.priceBuckets")}>
              <For each={s.priceBuckets ?? []}>
                {(bucket) => (
                  <button
                    type="button"
                    class={[Sel.priceBucket, bucket.selected && Sel.priceBucketOn]}
                    aria-pressed={bucket.selected ? "true" : "false"}
                    disabled={bucket.count === 0 && !bucket.selected}
                    onClick={() => send.onPriceBucket(bucket.index ?? 0)}
                  >
                    <span>{priceRangeLabel(bucket.min, bucket.max)}</span>{" "}
                    <Show when={bucket.count !== undefined && bucket.count !== null}>
                      <span class={Sel.priceBucketCount}>{formatNumber(bucket.count ?? 0)}</span>
                    </Show>
                  </button>
                )}
              </For>
            </div>
            <Select
              label={t("products.list.stock")}
              options={stockOptions()}
              value={s.stock ?? ALL}
              onChange={(value) => send.onStock(value === ALL ? null : value)}
            />
          </Collapsible.Content>
        </Collapsible>
        <Show when={activeFilters(s).length}>
          <div class={Sel.chips} aria-label={t("products.list.activeFilters")}>
            <For each={activeFilters(s)}>
              {(filter) => (
                <span class={Sel.chip}>
                  {filter.label}
                  <button
                    type="button"
                    class={Sel.chipRemove}
                    aria-label={t("products.list.removeFilter", { label: filter.label })}
                    onClick={() => send.onRemoveFilter(filter.id)}
                  >
                    <Icon name="close" size={12} />
                  </button>
                </span>
              )}
            </For>
            <Button size="sm" variant="ghost" onClick={() => send.onClearFilters()}>
              {t("products.list.clearFilters")}
            </Button>
          </div>
        </Show>
        <DataGrid
          ariaLabel={t("products.title")}
          rowKey={(row) => row.id ?? 0}
          columns={columns()}
          rows={s.rows ?? []}
          sort={s.sort}
          onSort={(sort) => send.onSort(sort)}
          onRowClick={(row) => send.onOpen(row.id ?? 0)}
          loading={s.loading}
          error={s.error ? tm(s.error.message) : undefined}
          onRetry={() => send.onRefresh()}
          empty={t("products.list.empty")}
          footer={
            <div class={[Sel.flexItemsCenter, Sel.gap8]}>
              <Select
                class={Sel.pageSize}
                ariaLabel={t("products.list.pageSize")}
                options={(s.pageSizes ?? [25, 50, 100]).map((n) => ({ value: String(n), label: t("products.list.perPage", { count: String(n) }) }))}
                value={String(s.pageSize ?? 25)}
                onChange={(value) => send.onPageSize(Number(value))}
              />
              <div class={Sel.flex1}>
                <Pagination page={s.page ?? 1} pageSize={s.pageSize ?? 25} total={s.total ?? 0} onPage={(page) => send.onPage(page)} />
              </div>
            </div>
          }
        />
      </div>
    </div>
  )
}

export function ProductListView(props: ViewProps): Element {
  return <ProductListScreen {...bridge.bindView(props, ProductListEmitter)} draw={drawView} />
}

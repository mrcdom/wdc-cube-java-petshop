import { flush } from "solid-js"
import { afterEach, beforeEach, describe, expect, test, vi } from "vitest"
import type { ProductListState } from "@root/generated/contract/presenter/restricted/products/list/ProductListScope"
import type { ProductSearchBoxState } from "@root/generated/contract/presenter/restricted/products/list/search/ProductSearchBoxScope"
import type { ProductImportState } from "@root/generated/contract/presenter/restricted/products/list/importing/ProductImportScope"
import type { ProductDetailState } from "@root/generated/contract/presenter/restricted/products/detail/ProductDetailScope"
import { type ProductListEvents, ProductListScreen, activeFilters } from "@root/views/restricted/products/ProductListView"
import { type ProductSearchBoxEvents, ProductSearchBoxScreen, SUGGEST_DELAY } from "@root/views/restricted/products/ProductSearchBoxView"
import { type ProductImportEvents, ProductImportScreen } from "@root/views/restricted/products/ProductImportView"
import { type ProductDetailEvents, ProductDetailScreen, marginLabel } from "@root/views/restricted/products/ProductDetailView"
import { buildTree } from "@root/views/restricted/products/CategoryTree"
import { type ProductCategoriesEvents, ProductCategoriesScreen, itemTree, kindLabel } from "@root/views/restricted/products/ProductCategoriesView"
import type { ProductCategoriesState } from "@root/generated/contract/presenter/restricted/products/categories/ProductCategoriesScope"
import { tagLabel } from "@root/views/restricted/products/labels"
import { formatMoney } from "@root/format"
import { t } from "@root/i18n"
import { button, childViews, click, draw, field, recorder, type } from "./support"
import GlobalSel from "@root/global-sel"
import CategoriesSel from "@root/views/restricted/products/categories-sel"
import ProductsSel from "@root/views/restricted/products/products-sel"
import { GraphExtent } from "@root/generated/contract/presenter/restricted/products/categories/GraphExtent"
import { ProductDetailTab } from "@root/generated/contract/presenter/restricted/products/detail/ProductDetailTab"

const LIST: ProductListState = {
  searchBoxViewId: "box-1",
  category: 2,
  selectedTags: ["caes"],
  priceMin: 2000,
  priceMax: 4999,
  priceFloor: 0,
  priceCeiling: 60000,
  stockFilters: ["OK", "LOW", "OUT_OF_STOCK", "ALERT"],
  categories: [
    { id: 1, name: "Cães", count: 30 },
    { id: 2, parentId: 1, name: "Brinquedos", count: 12 },
  ],
  tags: [
    { tag: "caes", count: 12, selected: true, empty: false },
    { tag: "super-premium", count: 0, selected: false, empty: true },
  ],
  stockCounts: [
    { status: "OK", count: 9 },
    { status: "LOW", count: 2 },
    { status: "OUT_OF_STOCK", count: 1 },
    { status: "ALERT", count: 3 },
  ],
  priceBuckets: [
    { index: 0, min: 0, max: 1999, count: 4, selected: false },
    { index: 1, min: 2000, max: 4999, count: 12, selected: true },
  ],
  page: 1,
  pageSize: 25,
  pageSizes: [25, 50, 100],
  sort: [],
  rows: [
    { id: 7, sku: "PC-00007", name: "Bola", categoryName: "Brinquedos", categoryPath: ["Cães", "Brinquedos"], supplierName: "Pet", price: 2990, stock: 3, stockStatus: "LOW", active: true, tags: ["caes"] },
  ],
  total: 12,
  unitName: "Paulista",
  canWrite: true,
}

describe("the products' list", () => {
  test("words the tags, builds the tree and lists the filters in force", () => {
    expect(tagLabel("caes")).toBe(t("products.tags.caes"))
    expect(tagLabel("super-premium")).toBe(t("products.tags.superPremium"))
    expect(tagLabel("feito-a-mao")).toBe("feito-a-mao")
    const tree = buildTree(LIST.categories ?? [])
    expect(tree.map((node) => node.category.id)).toEqual([1])
    expect(tree[0]!.children.map((node) => node.category.id)).toEqual([2])
    expect(activeFilters(LIST).map((filter) => filter.id)).toEqual(["category", "tag:caes", "price"])
    expect(activeFilters(LIST)[0]!.label).toBe("Cães › Brinquedos")
  })

  test("draws the panel, the search box and the grid, and sends the gestures", () => {
    const { send, sent } = recorder<ProductListEvents>()
    const { draw: stand, drawn } = childViews()
    const host = draw(() => <ProductListScreen scope={LIST} send={send} draw={stand} />)
    expect(drawn.map((each) => each.vsid)).toEqual(["box-1"])
    expect(host.textContent).toContain(formatMoney(2990))
    expect(host.textContent).toContain(`#${t("products.tags.caes")}`)
    const empty = [...host.querySelectorAll(`button.${ProductsSel.tag}`)].find((each) => each.textContent?.includes(t("products.tags.superPremium"))) as HTMLButtonElement
    expect(empty.disabled).toBe(true)
    click(host.querySelector(`[role=treeitem] .${GlobalSel.treeRow}`))
    click(host.querySelector(`button.${ProductsSel.tagOn}`))
    click(host.querySelector(`button.${ProductsSel.priceBucket}`))
    click(host.querySelector(`button.${GlobalSel.chipRemove}`))
    click(button(host, t("products.list.clearFilters")))
    click(host.querySelector(`[role=row].${GlobalSel.gridRowClick}`))
    click(button(host, t("products.list.import")))
    click(button(host, t("products.list.newProduct")))
    expect(sent).toEqual([
      { event: "onCategory", args: [1] },
      { event: "onToggleTag", args: ["caes"] },
      { event: "onPriceBucket", args: [0] },
      { event: "onRemoveFilter", args: ["category"] },
      { event: "onClearFilters", args: [] },
      { event: "onOpen", args: [7] },
      { event: "onImport", args: [] },
      { event: "onNew", args: [] },
    ])
  })
})

describe("the products' search box", () => {
  beforeEach(() => vi.useFakeTimers())
  afterEach(() => vi.useRealTimers())

  test("asks the suggestions once the typing rests, and applies the words or the one highlighted", () => {
    const { send, sent } = recorder<ProductSearchBoxEvents>()
    const state: ProductSearchBoxState = {
      search: "",
      suggestions: [
        { id: "NAME:Ração", kind: "NAME", value: "Ração", count: 3 },
        { id: "SKU:PC-1", kind: "SKU", value: "PC-1", count: 1 },
      ],
    }
    const host = draw(() => <ProductSearchBoxScreen scope={state} send={send} />)
    const input = host.querySelector("input[role=combobox]") as HTMLInputElement
    type(input, "ra")
    expect(sent).toEqual([])
    vi.advanceTimersByTime(SUGGEST_DELAY)
    // the list is portalled to the body
    expect(document.querySelectorAll("[role=option]")).toHaveLength(2)
    for (const key of ["ArrowDown", "ArrowDown", "Enter"]) {
      input.dispatchEvent(new KeyboardEvent("keydown", { key, bubbles: true }))
      flush()
    }
    click(button(host, t("products.list.search")))
    expect(sent).toEqual([
      { event: "onSuggest", args: ["ra"] },
      { event: "onPick", args: ["SKU:PC-1"] },
      { event: "onSearch", args: ["ra"] },
    ])
  })
})

describe("the products' search box, by the keyboard", () => {
  beforeEach(() => vi.useFakeTimers())
  afterEach(() => vi.useRealTimers())

  const press = (input: HTMLInputElement, key: string) => {
    input.dispatchEvent(new KeyboardEvent("keydown", { key, bubbles: true }))
    flush()
  }

  test("shows the search applied; Enter with none highlighted searches the words, Escape dismisses the list", () => {
    const { send, sent } = recorder<ProductSearchBoxEvents>()
    const state: ProductSearchBoxState = {
      search: "ração",
      suggestions: [{ id: "NAME:Ração", kind: "NAME", value: "Ração", count: 3 }],
    }
    const host = draw(() => <ProductSearchBoxScreen scope={state} send={send} />)
    const input = host.querySelector("input[role=combobox]") as HTMLInputElement
    expect(input.value).toBe("ração")
    expect(input.getAttribute("aria-expanded")).toBe("true")
    press(input, "Enter")
    press(input, "Escape")
    vi.advanceTimersByTime(SUGGEST_DELAY)
    expect(sent).toEqual([
      { event: "onSearch", args: ["ração"] },
      { event: "onDismiss", args: [] },
    ])
  })
})

describe("the import", () => {
  test("shows the columns it takes, and the template", () => {
    const { send, sent } = recorder<ProductImportEvents>()
    draw(() => <ProductImportScreen scope={{ phase: "CHOOSING" }} send={send} save={() => undefined} />)
    const dialog = document.querySelector("[role=dialog]") as HTMLElement
    expect(dialog.textContent).toContain(t("products.import.columns.category"))
    click(button(dialog, t("products.import.template")))
    expect(sent).toEqual([{ event: "onTemplate", args: [] }])
  })

  test("shows how far it got, and stops", () => {
    const { send, sent } = recorder<ProductImportEvents>()
    draw(() => <ProductImportScreen scope={{ phase: "IMPORTING", fileName: "a.csv", progress: 40 }} send={send} save={() => undefined} />)
    const dialog = document.querySelector("[role=dialog]") as HTMLElement
    expect(dialog.textContent).toContain(t("products.import.importing", { file: "a.csv", progress: "40" }))
    click(button(dialog, t("products.import.stop")))
    expect(sent).toEqual([{ event: "onStop", args: [] }])
  })

  test("shows what it did, the lines it did not take among it", () => {
    const done: ProductImportState = { phase: "DONE", fileName: "a.csv", created: 2, updated: 1, errors: [{ line: 4, message: "SKU PC-9 does not exist." }] }
    draw(() => <ProductImportScreen scope={done} send={recorder<ProductImportEvents>().send} save={() => undefined} />)
    const dialog = document.querySelector("[role=dialog]") as HTMLElement
    expect(dialog.textContent).toContain(t("products.import.rejected", { count: "1" }))
    expect(dialog.textContent).toContain("SKU PC-9 does not exist.")
  })
})

describe("the product's record", () => {
  test("sends what is typed, words the margin, and its doors", () => {
    expect(marginLabel(5980)).toContain("59")
    expect(marginLabel(undefined)).toBe("—")
    const { send, sent } = recorder<ProductDetailEvents>()
    const state: ProductDetailState = {
      product: 7,
      tab: ProductDetailTab.DATA,
      canWrite: true,
      sku: "PC-00007",
      title: "Bola",
      categoryPath: ["Cães", "Brinquedos"],
      stockTotal: 3,
      stockStatus: "LOW",
      name: "Bola",
      ean: "",
      price: "29.90",
      cost: "12.00",
      tags: "caes",
      active: true,
      categoryId: 2,
      supplierId: 1,
      margin: 5987,
      dirty: true,
      categoryOptions: [{ id: 2, label: "Cães › Brinquedos" }],
      supplierOptions: [{ id: 1, label: "Pet" }],
      levels: [{ unitId: 1, unitName: "Paulista", quantity: 3, minimum: 5, status: "LOW", batch: "" }],
    }
    const host = draw(() => <ProductDetailScreen scope={state} send={send} />)
    expect(host.textContent).toContain("PC-00007 · Cães › Brinquedos")
    type(field(host, t("products.detail.name")), "Bola grande")
    click(button(host, t("products.detail.save")))
    click(button(host, t("products.detail.delete")))
    click(button(host, t("products.detail.back")))
    expect(sent).toEqual([
      { event: "name", args: ["Bola grande"] },
      { event: "onSave", args: [] },
      { event: "onDelete", args: [] },
      { event: "onBack", args: [] },
    ])
  })
})

describe("the category model's editor", () => {
  test("words the lines, draws the tree and the focus's form, and sends the gestures", () => {
    expect(kindLabel("CONTAINS")).toBe(t("products.categories.contains"))
    expect(kindLabel("COMPATIBLE_WITH")).toBe(t("products.categories.relations.compatibleWith"))
    const items = [
      { id: 1, name: "Cães", count: 30 },
      { id: 2, parentId: 1, name: "Brinquedos", count: 0 },
    ]
    expect(itemTree(items).map((node) => [node.item.id, node.children.map((child) => child.item.id)])).toEqual([[1, [2]]])
    const { send, sent } = recorder<ProductCategoriesEvents>()
    const state: ProductCategoriesState = {
      canWrite: true,
      dirty: true,
      items,
      focus: 2,
      graphView: GraphExtent.BRANCH,
      graph: { concepts: [], links: [], positioned: true },
      name: "Brinquedos",
      attributes: "Cor",
      parentId: 1,
      parentOptions: [{ path: "" }, { id: 1, path: "Cães" }],
      relations: [{ kind: "COMPATIBLE_WITH", targetId: 1, targetName: "Cães" }],
      focusCount: 0,
      canDelete: true,
    }
    const host = draw(() => <ProductCategoriesScreen scope={state} send={send} />)
    expect(host.textContent).toContain(`${t("products.categories.relations.compatibleWith")} Cães`)
    click(host.querySelector(`.${CategoriesSel.catList} .${GlobalSel.treeRow}`))
    type(field(host, t("products.categories.name")), "Bolas")
    click(host.querySelector(`.${CategoriesSel.relations} .${GlobalSel.chipRemove}`))
    click(button(host, t("products.categories.addChild")))
    click(button(host, t("products.categories.save")))
    expect(sent).toEqual([
      { event: "onSelect", args: [1] },
      { event: "name", args: ["Bolas"] },
      { event: "onRemoveRelation", args: ["COMPATIBLE_WITH", 1] },
      { event: "onAddChild", args: [] },
      { event: "onSave", args: [] },
    ])
  })
})

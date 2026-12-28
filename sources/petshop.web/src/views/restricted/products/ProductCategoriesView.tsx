// The category model's editor: the tree on the left, the graph (the branch of the category in focus or the whole
// catalog; dragging from one concept to another relates them, a double click renames, the right button opens the menu,
// "Arrange as a tree"), and the category in focus on the right. Discard, or save the whole model.
import { For, Show, createEffect, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  ProductCategoriesEmitter,
  type ProductCategoriesState,
} from "@root/generated/contract/presenter/restricted/products/categories/ProductCategoriesScope"
import type { Item } from "@root/generated/contract/presenter/restricted/products/categories/Item"
import { Button, Card, GraphEditor, PageHeader, Segmented, Select, TextField } from "@root/components/ui"
import { formatNumber } from "@root/format"
import { type MessageKey, segmentOf, t, tm } from "@root/i18n"
import Sel from "./categories-sel"
import ProductsSel from "./products-sel"
import { MenuOption } from "@root/generated/contract/presenter/restricted/products/categories/MenuOption"
import { GraphExtent } from "@root/generated/contract/presenter/restricted/products/categories/GraphExtent"

export type ProductCategoriesEvents = Pick<
  ProductCategoriesEmitter,
  | "onSelect"
  | "onSyncName"
  | "onSyncAttributes"
  | "onParent"
  | "onAddChild"
  | "onAddRoot"
  | "onDelete"
  | "onRemoveRelation"
  | "onConnect"
  | "onRename"
  | "onMoveConcept"
  | "onMenu"
  | "onGraphView"
  | "onSave"
  | "onDiscard"
  | "onBack"
  | "onShowProducts"
>

/** The graph's views. */
const VIEWS = Object.values(GraphExtent)

/** A concept's menu: the options the presentation takes. */
const MENU = Object.values(MenuOption)

/** A line's kind: CONTAINS, IS_A or COMPATIBLE_WITH. */
export const kindLabel = (kind: string | undefined) =>
  kind === "CONTAINS" ? t("products.categories.contains") : t(`products.categories.relations.${segmentOf(kind ?? "")}` as MessageKey)

/** The depth of a category in the tree. */
export function depthOf(items: readonly Item[], id: number | undefined): number {
  let depth = 0
  let current = items.find((item) => item.id === id)
  while (current && current.parentId !== undefined && current.parentId !== null && depth < 10) {
    const parentId = current.parentId
    current = items.find((item) => item.id === parentId)
    depth++
  }
  return depth
}

export function ProductCategoriesScreen(props: { scope: ProductCategoriesState; send: ProductCategoriesEvents }): Element {
  const s = props.scope
  const send = props.send
  const [arrangeRequest, setArrangeRequest] = createSignal(0)
  const [name, setName] = createSignal(s.name ?? "")
  const [attributes, setAttributes] = createSignal(s.attributes ?? "")
  createEffect(
    () => s.name ?? "",
    (value) => {
      setName(value)
    },
  )
  createEffect(
    () => s.attributes ?? "",
    (value) => {
      setAttributes(value)
    },
  )
  const items = () => s.items ?? []
  const hasFocus = () => s.focus !== undefined && s.focus !== null && items().some((item) => item.id === s.focus)
  const focusLabel = () => {
    if (!hasFocus()) return t("products.categories.noFocus")
    const count = t("products.count", { count: String(s.focusCount ?? 0), qty: formatNumber(s.focusCount) })
    return t("products.categories.focusLabel", { name: s.name || t("products.categories.noName"), count })
  }
  const nodes = () =>
    (s.graph?.concepts ?? []).map((concept) => ({
      id: concept.id ?? "",
      name: concept.name ?? "",
      x: concept.x ?? 0,
      y: concept.y ?? 0,
      root: !!concept.root,
      detail: (concept.attributes ?? []).length ? t("products.categories.attributesOf", { list: (concept.attributes ?? []).join(", ") }) : "",
    }))
  const edges = () => (s.graph?.links ?? []).map((link) => ({ from: link.from ?? "", to: link.to ?? "", label: kindLabel(link.kind) }))
  const parentOptions = () =>
    (s.parentOptions ?? []).map((option) => ({
      value: option.id === undefined || option.id === null ? "0" : String(option.id),
      label: option.path || t("products.categories.topLevel"),
    }))
  return (
    <div class={Sel.categories}>
      <PageHeader
        title={t("products.categories.title")}
        subtitle={s.dirty ? t("products.categories.dirty") : t("products.categories.clean")}
        actions={
          <>
            <Button icon="chevron-left" onClick={() => send.onBack()}>
              {t("products.categories.back")}
            </Button>
            <Show when={s.canWrite}>
              <Button disabled={!s.dirty} onClick={() => send.onDiscard()}>
                {t("products.categories.discard")}
              </Button>
              <Button variant="primary" disabled={!s.dirty} onClick={() => send.onSave()}>
                {t("products.categories.save")}
              </Button>
            </Show>
          </>
        }
      />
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
      <div class={[Sel.layout, s.loading && ProductsSel.loading]} aria-busy={s.loading ? "true" : "false"}>
        <Card class={Sel.categoriesTree} title={t("products.categories.tree")}>
          <ul class={Sel.catList} role="tree" aria-label={t("products.categories.title")}>
            <For each={items()} keyed={(item: Item) => item.id}>
              {(item) => (
                <li role="treeitem" aria-selected={item().id === s.focus ? "true" : "false"}>
                  <button
                    type="button"
                    class={[Sel.treeRow, Sel.treeAll, item().id === s.focus && Sel.treeRowOn]}
                    style={{ "padding-left": `${8 + depthOf(items(), item().id) * 14}px` }}
                    onClick={() => send.onSelect(item().id ?? 0)}
                  >
                    <span>{item().name}</span>
                    <span class={Sel.treeCount}>{formatNumber(item().count)}</span>
                  </button>
                </li>
              )}
            </For>
          </ul>
          <Show when={s.canWrite}>
            <Button size="sm" variant="ghost" onClick={() => send.onAddRoot()}>
              {t("products.categories.addRoot")}
            </Button>
          </Show>
        </Card>

        <div class={Sel.categoriesGraph}>
          <div class={[Sel.flexItemsCenter, Sel.gap8]}>
            <Segmented
              ariaLabel={t("products.categories.graphViews")}
              options={VIEWS.map((view) => ({ value: view, label: t(`products.categories.views.${segmentOf(view)}` as MessageKey) }))}
              value={s.graphView ?? GraphExtent.BRANCH}
              onChange={(view) => send.onGraphView(view)}
            />
            <Show when={s.graphView === GraphExtent.ALL}>
              <Button size="sm" onClick={() => setArrangeRequest(arrangeRequest() + 1)}>
                {t("products.categories.arrange")}
              </Button>
            </Show>
            <div class={Sel.flex1} />
            <span class={[Sel.textSecondary, Sel.hint]}>{t("products.categories.graphHint")}</span>
          </div>
          <GraphEditor
            ariaLabel={t("products.categories.graph")}
            nodes={nodes()}
            edges={edges()}
            version={s.graph}
            autoLayout={!s.graph?.positioned}
            arrangeRequest={arrangeRequest()}
            treeLabel={t("products.categories.contains")}
            selected={hasFocus() ? `c${s.focus}` : undefined}
            readOnly={!s.canWrite}
            menu={MENU.map((code) => ({
              code,
              label: t(`products.categories.menu.${segmentOf(code)}` as MessageKey),
              danger: code === "DELETE",
            }))}
            onSelect={(id) => send.onMenu(MenuOption.FOCUS, id)}
            onMove={(id, x, y) => send.onMoveConcept(id, Math.round(x), Math.round(y))}
            onConnect={(from, to) => send.onConnect(from, to)}
            onRename={(id, value) => send.onRename(id, value)}
            // the editor hands back the code of the option chosen: one of MENU's
            onMenu={(code, id) => send.onMenu(code as MenuOption, id)}
          />
        </div>

        <Card class={Sel.focus} title={t("products.categories.focus")}>
          <p class={Sel.textSecondary}>{focusLabel()}</p>
          <Show when={hasFocus()}>
            <div class={[Sel.flexCol, Sel.gap12]}>
              <TextField
                label={t("products.categories.name")}
                value={name()}
                onInput={(value) => {
                  setName(value)
                  send.onSyncName(value)
                }}
              />
              <Select
                label={t("products.categories.parent")}
                options={parentOptions()}
                value={s.parentId === undefined || s.parentId === null ? "0" : String(s.parentId)}
                onChange={(value) => send.onParent(Number(value))}
              />
              <TextField
                label={t("products.categories.attributes")}
                multiline
                value={attributes()}
                onInput={(value) => {
                  setAttributes(value)
                  send.onSyncAttributes(value)
                }}
                description={t("products.categories.attributesHint")}
              />
              <div>
                <div class={Sel.fieldLabel}>{t("products.categories.relationsTitle")}</div>
                <Show when={(s.relations ?? []).length} fallback={<p class={Sel.textSecondary}>{t("products.categories.noRelations")}</p>}>
                  <ul class={Sel.relations}>
                    <For each={s.relations ?? []}>
                      {(relation) => {
                        const label = `${kindLabel(relation.kind)} ${relation.targetName ?? ""}`
                        return (
                          <li>
                            <span>{label}</span>
                            <button
                              type="button"
                              class={Sel.chipRemove}
                              aria-label={t("products.categories.removeRelation", { label })}
                              onClick={() => send.onRemoveRelation(relation.kind ?? null, relation.targetId ?? 0)}
                            >
                              ×
                            </button>
                          </li>
                        )
                      }}
                    </For>
                  </ul>
                </Show>
              </div>
              <div class={[Sel.flexItemsCenter, Sel.gap8, Sel.actions]}>
                <Show when={s.canWrite}>
                  <Button size="sm" onClick={() => send.onAddChild()}>
                    {t("products.categories.addChild")}
                  </Button>
                </Show>
                <Button size="sm" onClick={() => send.onShowProducts()}>
                  {t("products.categories.showProducts")}
                </Button>
                <Show when={s.canWrite}>
                  <Button size="sm" variant="danger" disabled={!s.canDelete} title={s.deleteHint ? tm(s.deleteHint) : undefined} onClick={() => send.onDelete()}>
                    {t("products.categories.delete")}
                  </Button>
                </Show>
              </div>
              <Show when={s.deleteHint}>
                <span class={Sel.textSecondary}>{tm(s.deleteHint)}</span>
              </Show>
            </div>
          </Show>
        </Card>
      </div>
    </div>
  )
}

export function ProductCategoriesView(props: ViewProps): Element {
  return <ProductCategoriesScreen {...bridge.bindView(props, ProductCategoriesEmitter)} />
}

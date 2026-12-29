// The category model's editor: the tree on the left, the graph (the branch of the category in focus or the whole
// catalog; dragging from one concept to another relates them, a double click renames, the right button opens the menu,
// "Arrange as a tree"), and the category in focus on the right. Discard, or save the whole model.
import { For, Show, createEffect, createMemo, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  ProductCategoriesEmitter,
  type ProductCategoriesState,
} from "@root/generated/contract/presenter/restricted/products/categories/ProductCategoriesScope"
import type { Item } from "@root/generated/contract/presenter/restricted/products/categories/Item"
import { Button, Card, GraphEditor, PageHeader, Segmented, Select, TextField, Tree, toggled } from "@root/components/ui"
import { formatNumber } from "@root/format"
import { type MessageKey, segmentOf, t, tm } from "@root/i18n"
import Sel from "./categories-sel"
import ProductsSel from "./products-sel"
import { MenuOption } from "@root/generated/contract/presenter/restricted/products/categories/MenuOption"
import { GraphExtent } from "@root/generated/contract/presenter/restricted/products/categories/GraphExtent"

export type ProductCategoriesEvents = Pick<
  ProductCategoriesEmitter,
  | "onSelect"
  | "name"
  | "attributes"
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

/** A category with its children, in the order the model lists them. */
export type ItemNode = { item: Item; children: ItemNode[] }

/** The model's categories as a tree, by their parents; one whose parent is not listed is a root. */
export function itemTree(items: readonly Item[]): ItemNode[] {
  const nodes = new Map(items.map((item) => [item.id, { item, children: [] as ItemNode[] }]))
  const roots: ItemNode[] = []
  for (const node of nodes.values()) {
    const parentId = node.item.parentId
    const parent = parentId === undefined || parentId === null ? undefined : nodes.get(parentId)
    ;(parent && parent !== node ? parent.children : roots).push(node)
  }
  return roots
}

export function ProductCategoriesScreen(props: { scope: ProductCategoriesState; send: ProductCategoriesEvents }): Element {
  const s = props.scope
  const send = props.send
  const [arrangeRequest, setArrangeRequest] = createSignal(0)
  const [name, setName] = createSignal(s.name ?? "")
  createEffect(
    () => s.name ?? "",
    (value) => {
      setName(value)
    },
  )
  const items = () => s.items ?? []
  const tree = createMemo(() => itemTree(items()))
  // the whole model is open but for what the user closed
  const [closed, setClosed] = createSignal<ReadonlySet<number>>(new Set())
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
        <output class={Sel.notice}>
          {tm(s.notice)}
        </output>
      </Show>
      <div class={[Sel.layout, s.loading && ProductsSel.loading]} aria-busy={s.loading ? "true" : "false"}>
        <Card class={Sel.categoriesTree} title={t("products.categories.tree")}>
          <Tree<ItemNode>
            class={Sel.catList}
            label={t("products.categories.title")}
            nodes={tree()}
            keyOf={(node) => String(node.item.id)}
            childrenOf={(node) => node.children}
            isOpen={(node) => !closed().has(node.item.id ?? 0)}
            onOpenChange={(node, value) => setClosed(toggled(closed(), node.item.id ?? 0, !value))}
            isSelected={(node) => node.item.id === s.focus}
            onActivate={(node) => send.onSelect(node.item.id ?? 0)}
          >
            {(node) => (
              <>
                <span>{node.item.name}</span>
                <span class={Sel.treeCount}>{formatNumber(node.item.count)}</span>
              </>
            )}
          </Tree>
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
                  send.name(value)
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
                value={s.attributes ?? ""}
                onInput={send.attributes}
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

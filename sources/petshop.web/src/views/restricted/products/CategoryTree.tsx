// The categories' tree of the products' panel: each with its products and its descendants'. What is open is the
// view's; the category chosen is the address's.
import { For, Show, createMemo, createSignal, type Element } from "solid-js"
import type { CategoryOption } from "@root/generated/contract/presenter/restricted/products/list/CategoryOption"
import { Icon } from "@root/components/ui"
import { formatNumber } from "@root/format"
import { LANGUAGE, t } from "@root/i18n"
import Sel from "./products-sel"

type TreeNode = { category: CategoryOption; children: TreeNode[] }

const collator = new Intl.Collator(LANGUAGE)

export function buildTree(categories: readonly CategoryOption[]): TreeNode[] {
  const nodes = new Map(categories.map((category) => [category.id, { category, children: [] as TreeNode[] }]))
  const roots: TreeNode[] = []
  for (const node of nodes.values()) {
    const parentId = node.category.parentId
    const parent = parentId === undefined || parentId === null ? undefined : nodes.get(parentId)
    ;(parent ? parent.children : roots).push(node)
  }
  const sort = (list: TreeNode[]) => {
    list.sort((a, b) => collator.compare(a.category.name ?? "", b.category.name ?? ""))
    list.forEach((node) => sort(node.children))
  }
  sort(roots)
  return roots
}

export function CategoryTree(props: {
  categories: readonly CategoryOption[]
  selected: number | undefined | null
  onSelect: (id: number | undefined) => void
}): Element {
  const tree = createMemo(() => buildTree(props.categories))
  const [open, setOpen] = createSignal<ReadonlySet<number>>(new Set())
  /** Open: the ones opened by hand and the path to the category chosen. */
  const isOpen = (id: number) => {
    if (open().has(id)) return true
    let current = props.categories.find((c) => c.id === props.selected)
    for (let guard = 0; current && current.parentId !== undefined && current.parentId !== null && guard < 10; guard++) {
      if (current.parentId === id) return true
      const parentId = current.parentId
      current = props.categories.find((c) => c.id === parentId)
    }
    return false
  }
  const toggle = (id: number) => {
    const next = new Set(open())
    if (!next.delete(id)) next.add(id)
    setOpen(next)
  }
  const Node = (nodeProps: { node: TreeNode; depth: number }): Element => {
    const c = () => nodeProps.node.category
    const id = () => c().id ?? 0
    const branch = () => nodeProps.node.children.length > 0
    return (
      <li
        role="treeitem"
        aria-expanded={branch() ? (isOpen(id()) ? "true" : "false") : undefined}
        aria-selected={props.selected === id() ? "true" : "false"}
      >
        <div class={[Sel.treeRow, props.selected === id() && Sel.treeRowOn]} style={{ "padding-left": `${nodeProps.depth * 14 + 4}px` }}>
          <button
            type="button"
            class={Sel.treeTwist}
            tabindex={-1}
            aria-hidden="true"
            style={{ visibility: branch() ? "visible" : "hidden" }}
            onClick={() => toggle(id())}
          >
            <Icon name={isOpen(id()) ? "chevron-down" : "chevron-right"} size={14} />
          </button>
          <button type="button" class={Sel.treeLabel} onClick={() => props.onSelect(props.selected === id() ? undefined : id())}>
            <span>{c().name}</span>
            <span class={Sel.treeCount}>{formatNumber(c().count)}</span>
          </button>
        </div>
        <Show when={branch() && isOpen(id())}>
          <ul role="group">
            <For each={nodeProps.node.children} keyed={(child: TreeNode) => child.category.id}>
              {(child) => <Node node={child()} depth={nodeProps.depth + 1} />}
            </For>
          </ul>
        </Show>
      </li>
    )
  }
  return (
    <div class={Sel.tree}>
      <button
        type="button"
        class={[Sel.treeRow, Sel.treeAll, (props.selected === undefined || props.selected === null) && Sel.treeRowOn]}
        onClick={() => props.onSelect(undefined)}
      >
        <span>{t("products.list.allCategories")}</span>
        <span class={Sel.treeCount}>{formatNumber(tree().reduce((sum, node) => sum + (node.category.count ?? 0), 0))}</span>
      </button>
      <ul role="tree" aria-label={t("products.list.categories")}>
        <For each={tree()} keyed={(node: TreeNode) => node.category.id}>
          {(node) => <Node node={node()} depth={0} />}
        </For>
      </ul>
    </div>
  )
}

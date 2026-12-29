// The categories' tree of the products' panel: each with its products and its descendants'. What is open is the
// view's; the category chosen is the address's.
import { createMemo, createSignal, type Element } from "solid-js"
import type { CategoryOption } from "@root/generated/contract/presenter/restricted/products/list/CategoryOption"
import { Tree, toggled } from "@root/components/ui"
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
  // opened and closed by hand: the path to the category chosen is open until it is closed
  const [opened, setOpened] = createSignal<ReadonlySet<number>>(new Set())
  const [closed, setClosed] = createSignal<ReadonlySet<number>>(new Set())
  /** Whether the chosen category is below `id`. */
  const onPath = (id: number) => {
    let current = props.categories.find((c) => c.id === props.selected)
    for (let guard = 0; current && current.parentId !== undefined && current.parentId !== null && guard < 10; guard++) {
      if (current.parentId === id) return true
      const parentId = current.parentId
      current = props.categories.find((c) => c.id === parentId)
    }
    return false
  }
  const isOpen = (id: number) => !closed().has(id) && (opened().has(id) || onPath(id))
  const setNodeOpen = (id: number, value: boolean) => {
    setOpened(toggled(opened(), id, value))
    setClosed(toggled(closed(), id, !value))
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
      <Tree<TreeNode>
        label={t("products.list.categories")}
        nodes={tree()}
        keyOf={(node) => String(node.category.id)}
        childrenOf={(node) => node.children}
        isOpen={(node) => isOpen(node.category.id ?? 0)}
        onOpenChange={(node, value) => setNodeOpen(node.category.id ?? 0, value)}
        isSelected={(node) => props.selected === node.category.id}
        onActivate={(node) => props.onSelect(props.selected === node.category.id ? undefined : node.category.id)}
      >
        {(node) => (
          <>
            <span>{node.category.name}</span>
            <span class={Sel.treeCount}>{formatNumber(node.category.count)}</span>
          </>
        )}
      </Tree>
    </div>
  )
}

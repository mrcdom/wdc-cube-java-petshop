// The breeds: the taxonomy species, group, breed as a tree, a radial chart centered on the node picked (the path to it
// above, to go back), and the breed in focus with its figures.
import { For, Show, createMemo, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { BreedsEmitter, type BreedsState } from "@root/generated/contract/presenter/restricted/breeds/BreedsScope"
import type { TaxonNode } from "@root/generated/contract/presenter/restricted/breeds/TaxonNode"
import { Button, Card, Chart, CHART_COLORS, cssVar, Icon, PageHeader, type ChartOption } from "@root/components/ui"
import { formatNumber } from "@root/format"
import { LANGUAGE, t, tm } from "@root/i18n"
import Sel from "./breeds-sel"
import { TaxonKind } from "@root/generated/contract/presenter/restricted/breeds/TaxonKind"

export type BreedsEvents = Pick<BreedsEmitter, "onFocusBreed" | "onFocusNode" | "onRetry">

/** A node's name: the root's is the catalog's. */
export const nameOf = (node: TaxonNode | undefined) => (node?.kind === TaxonKind.ROOT ? t("breeds.root") : (node?.name ?? ""))

/** The path from the root to the node (both in), or empty. */
export function pathTo(root: TaxonNode, id: string | undefined): TaxonNode[] {
  if (root.id === id) return [root]
  for (const child of root.children ?? []) {
    const path = pathTo(child, id)
    if (path.length) return [root, ...path]
  }
  return []
}

/** The node of an id, or none. */
export function findNode(root: TaxonNode, id: string): TaxonNode | undefined {
  return pathTo(root, id).at(-1)
}

const share = new Intl.NumberFormat(LANGUAGE, { maximumFractionDigits: 1 })

/** The list's tree: the branches opened by hand, and the path to the node picked. */
function TaxonTree(props: { root: TaxonNode; selected: string; openPath: TaxonNode[]; onPick: (node: TaxonNode) => void }): Element {
  const [open, setOpen] = createSignal<ReadonlySet<string>>(new Set())
  const isOpen = (id: string) => open().has(id) || props.openPath.some((node) => node.id === id)
  const toggle = (id: string) => {
    const next = new Set(open())
    if (!next.delete(id)) next.add(id)
    setOpen(next)
  }
  const Node = (nodeProps: { node: TaxonNode; depth: number }): Element => {
    const n = () => nodeProps.node
    const branch = () => (n().children ?? []).length > 0
    const id = () => n().id ?? ""
    return (
      <li
        role="treeitem"
        aria-expanded={branch() ? (isOpen(id()) ? "true" : "false") : undefined}
        aria-selected={props.selected === id() ? "true" : "false"}
      >
        <div
          class={[Sel.treeRow, props.selected === id() && Sel.treeRowOn]}
          style={{ "padding-left": `${nodeProps.depth * 14 + 4}px` }}
        >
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
          <button type="button" class={Sel.treeLabel} onClick={() => props.onPick(n())}>
            <span>{nameOf(n())}</span>
            <span class={Sel.treeCount}>{formatNumber(n().pets)}</span>
          </button>
        </div>
        <Show when={branch() && isOpen(id())}>
          <ul role="group">
            <For each={n().children ?? []}>{(child) => <Node node={child} depth={nodeProps.depth + 1} />}</For>
          </ul>
        </Show>
      </li>
    )
  }
  return (
    <ul class={Sel.tree} role="tree" aria-label={t("breeds.tree")}>
      <Node node={props.root} depth={0} />
    </ul>
  )
}

export function BreedsScreen(props: { scope: BreedsState; send: BreedsEvents }): Element {
  const s = props.scope
  const send = props.send
  const path = createMemo(() => (s.tree ? pathTo(s.tree, s.centerId) : []))
  const center = () => path().at(-1) ?? s.tree
  const pick = (node: TaxonNode) => {
    const breed = node.kind === TaxonKind.BREED ? Number((node.id ?? "").replace(/^b:/, "")) : undefined
    if (breed !== undefined) send.onFocusBreed(breed)
    else send.onFocusNode(node.id ?? "")
  }
  const option = (): ChartOption => {
    const root = center()
    if (!root) return {}
    // each species (or the center's branch) has a color of its own
    const branchColor = (index: number) => CHART_COLORS[index % CHART_COLORS.length]!
    const toData = (node: TaxonNode, depth: number, branch: number): Record<string, unknown> => ({
      name: nameOf(node),
      value: node.pets,
      nodeId: node.id,
      symbolSize: depth === 0 ? 18 : Math.max(5, Math.min(16, 4 + Math.sqrt(node.pets ?? 0))),
      itemStyle: { color: depth === 0 ? cssVar("--brand-800") : branchColor(branch), borderColor: "#fff" },
      label: depth === 0 ? { fontWeight: 700, fontSize: 13, rotate: 0, position: "top" } : undefined,
      children:
        depth < 2 ? (node.children ?? []).map((child, index) => toData(child, depth + 1, depth === 0 ? index : branch)) : undefined,
    })
    return {
      tooltip: {
        formatter: (p: { data: { name: string; value: number } }) =>
          t("breeds.tooltip", { name: p.data.name, pets: formatNumber(p.data.value) }),
      },
      series: [
        {
          type: "tree",
          layout: "radial",
          top: "16%",
          bottom: "16%",
          left: "16%",
          right: "16%",
          data: [toData(root, 0, 0)],
          symbol: "circle",
          initialTreeDepth: -1,
          expandAndCollapse: false,
          roam: true,
          animationDurationUpdate: 500,
          label: { fontSize: 11, color: cssVar("--ink") },
          lineStyle: { color: cssVar("--line"), width: 1.2, curveness: 0.4 },
        },
      ],
    }
  }
  const summary = () =>
    s.tree
      ? t("breeds.summary", {
          species: formatNumber(s.speciesCount),
          breeds: formatNumber(s.breedCount),
          pets: formatNumber(s.petCount),
        })
      : ""
  const facts = (): [string, string][] =>
    s.focusName
      ? [
          [t("breeds.species"), s.focusSpecies ?? ""],
          [t("breeds.group"), s.focusGroup ?? ""],
          [t("breeds.pets"), formatNumber(s.focusPets)],
          [t("breeds.inSpecies"), t("breeds.inSpeciesValue", { share: share.format(s.focusShare ?? 0) })],
          [t("breeds.inGroup"), t("breeds.inGroupValue", { pets: formatNumber(s.focusGroupPets) })],
        ]
      : []
  return (
    <div>
      <PageHeader title={t("breeds.title")} subtitle={summary()} />
      <Show when={s.error}>
        <p class={Sel.formError} role="alert">
          {tm(s.error?.message)}{" "}
          <Button size="sm" onClick={() => send.onRetry()}>
            {t("breeds.retry")}
          </Button>
        </p>
      </Show>
      <Show when={s.tree} fallback={<p class={Sel.textSecondary}>{s.loading ? t("breeds.loading") : ""}</p>}>
        {(tree) => (
          <div class={Sel.layout}>
            <Card class={Sel.breedsTree} title={t("breeds.tree")}>
              <TaxonTree root={tree()} selected={s.centerId ?? "root"} openPath={path()} onPick={pick} />
            </Card>
            <Card>
              <nav class={Sel.crumbs} aria-label={t("breeds.path")}>
                <For each={path()}>
                  {(node, index) => (
                    <>
                      <Show when={index() > 0}>
                        <Icon name="chevron-right" size={14} />
                      </Show>
                      <button
                        type="button"
                        class={[Sel.crumb, index() === path().length - 1 && Sel.crumbOn]}
                        onClick={() => pick(node)}
                      >
                        {nameOf(node)}
                      </button>
                    </>
                  )}
                </For>
              </nav>
              <Chart
                option={option()}
                height={540}
                ariaLabel={t("breeds.chartLabel", { name: nameOf(center()) })}
                onClick={(p) => {
                  const id = (p.data as { nodeId?: string } | undefined)?.nodeId
                  const node = id ? findNode(tree(), id) : undefined
                  if (node && node.id !== s.centerId) pick(node)
                }}
              />
              <p class={[Sel.textSecondary, Sel.hint]}>{t("breeds.hint")}</p>
            </Card>
            <Card class={Sel.focus} title={s.focusName || t("breeds.focus")}>
              <Show when={facts().length} fallback={<p class={Sel.textSecondary}>{t("breeds.pick")}</p>}>
                <dl class={Sel.facts}>
                  <For each={facts()}>
                    {([label, value]) => (
                      <>
                        <dt>{label}</dt>
                        <dd>{value}</dd>
                      </>
                    )}
                  </For>
                </dl>
              </Show>
            </Card>
          </div>
        )}
      </Show>
    </div>
  )
}

export function BreedsView(props: ViewProps) {
  return <BreedsScreen {...bridge.bindView(props, BreedsEmitter)} />
}

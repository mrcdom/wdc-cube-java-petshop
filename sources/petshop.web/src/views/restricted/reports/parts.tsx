// What the reports' tabs share: the frame of a load (waiting, the failure, the content after the first load), the
// table of a tree whose branches open, and the icicle (d3-hierarchy's partition, drawn in SVG).
import { For, Show, createMemo, createSignal, untrack, type Element } from "solid-js"
import { hierarchy, partition } from "d3-hierarchy"
import { Button, CHART_COLORS, cssVar, Icon } from "@root/components/ui"
import type { ScopeError } from "@root/generated/contract/br/com/wdc/framework/cube/ScopeError"
import { t, tm } from "@root/i18n"
import type { DrawnNode } from "./labels"
import Sel from "./reports-sel"

/** The load state every tab's scope has. */
export type TabLoad = { loading?: boolean; ready?: boolean; error?: ScopeError }

export function TabFrame(props: { tab: TabLoad; onRetry: () => void; children?: Element }): Element {
  return (
    <div class={[[Sel.flexCol, Sel.gap12], props.tab.loading && props.tab.ready && Sel.reloading]} aria-busy={props.tab.loading ? "true" : "false"}>
      <Show when={props.tab.error}>
        <p class={Sel.formError} role="alert">
          {tm(props.tab.error?.message)}{" "}
          <Button size="sm" onClick={() => props.onRetry()}>
            {t("reports.retry")}
          </Button>
        </p>
      </Show>
      <Show when={props.tab.ready} fallback={<p class={Sel.textSecondary}>{props.tab.loading ? t("reports.loading") : ""}</p>}>
        {props.children}
      </Show>
    </div>
  )
}

/** A tree's table: name, value and share, the branches opened and closed. */
export function TreeTable(props: { root: DrawnNode }): Element {
  // starts with the root open (read once, on purpose)
  const [open, setOpen] = createSignal<ReadonlySet<string>>(new Set([untrack(() => props.root.id)]))
  const toggle = (id: string) => {
    const next = new Set(open())
    if (!next.delete(id)) next.add(id)
    setOpen(next)
  }
  const rows = () => {
    const out: { node: DrawnNode; depth: number }[] = []
    const walk = (node: DrawnNode, depth: number) => {
      out.push({ node, depth })
      if (open().has(node.id)) node.children.forEach((child) => walk(child, depth + 1))
    }
    walk(props.root, 0)
    return out
  }
  return (
    <table class={[Sel.table, Sel.treeTable]}>
      <thead>
        <tr>
          <th>{t("reports.tree.name")}</th>
          <th class={Sel.num}>{t("reports.tree.value")}</th>
          <th class={Sel.num}>{t("reports.tree.share")}</th>
        </tr>
      </thead>
      <tbody>
        <For each={rows()}>
          {(row) => (
            <tr>
              <td style={{ "padding-left": `${8 + row.depth * 18}px` }}>
                <Show when={row.node.children.length} fallback={<span class={Sel.treePad} />}>
                  <button
                    type="button"
                    class={Sel.treeTwist}
                    aria-expanded={open().has(row.node.id) ? "true" : "false"}
                    aria-label={t("reports.tree.open", { name: row.node.name })}
                    onClick={() => toggle(row.node.id)}
                  >
                    <Icon name={open().has(row.node.id) ? "chevron-down" : "chevron-right"} size={14} />
                  </button>
                </Show>
                {row.node.name}
              </td>
              <td class={Sel.num}>{row.node.valueLabel}</td>
              <td class={Sel.num}>{row.node.shareLabel}</td>
            </tr>
          )}
        </For>
      </tbody>
    </table>
  )
}

/** The icicle: a block per node, a band per level; a block zooms in, the top band goes back. */
export function Icicle(props: { root: DrawnNode; height?: number }): Element {
  const [focus, setFocus] = createSignal<DrawnNode | undefined>()
  const shown = () => focus() ?? props.root
  const W = 1000
  const H = () => props.height ?? 360
  const boxes = createMemo(() => {
    const root = hierarchy(shown(), (node) => node.children)
      .sum((node) => (node.children.length ? 0 : node.value))
      .sort((a, b) => (b.value ?? 0) - (a.value ?? 0))
    return partition<DrawnNode>()
      .size([W, H()])
      .padding(1)(root)
      .descendants()
      .filter((box) => box.x1 - box.x0 > 1)
  })
  type Box = ReturnType<typeof boxes>[number]
  // the first level's branch gives the color; the lower levels are lighter
  const colorOf = (box: Box) => {
    if (box.depth === 0) return cssVar("--brand-800")
    const branch = box.ancestors().find((a) => a.depth === 1)!
    return CHART_COLORS[(branch.parent?.children?.indexOf(branch) ?? 0) % CHART_COLORS.length]!
  }
  return (
    <svg class={Sel.icicle} viewBox={`0 0 ${W} ${H()}`} role="img" aria-label={t("reports.tree.icicle", { name: shown().name })}>
      <For each={boxes()}>
        {(box) => {
          const width = () => box.x1 - box.x0
          return (
            <g
              class={Sel.icicleBox}
              onClick={() => {
                if (box.depth === 0) setFocus(undefined)
                else if (box.data.children.length) setFocus(box.data)
              }}
              style={{ cursor: cursorOf(box.depth === 0 && !!focus(), box.data.children.length > 0) }}
            >
              <title>{box.data.hint}</title>
              <rect
                x={box.x0}
                y={box.y0}
                width={width()}
                height={box.y1 - box.y0}
                fill={colorOf(box)}
                opacity={box.depth === 0 ? 1 : 1 - Math.min(0.5, (box.depth - 1) * 0.18)}
              />
              <Show when={width() > 60}>
                <text x={box.x0 + 6} y={box.y0 + 18} class={Sel.icicleText}>
                  {box.data.name.length > width() / 8 ? `${box.data.name.slice(0, Math.floor(width() / 8) - 1)}…` : box.data.name}
                </text>
              </Show>
            </g>
          )
        }}
      </For>
    </svg>
  )
}

/** The pointer over a box: out of the zoom at the top, into it over a box with children. */
function cursorOf(zoomedTop: boolean, hasChildren: boolean): string {
  if (zoomedTop) return "zoom-out"
  return hasChildren ? "zoom-in" : "default"
}

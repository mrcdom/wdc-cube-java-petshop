// A tab of a tree: the catalog's revenue and the top products as a treemap, the visited pets as a sunburst, the
// stock's value as an icicle; and the tree's table.
import { Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { TreeReportEmitter, type TreeReportState } from "@root/generated/contract/presenter/restricted/reports/TreeReportScope"
import { Card, Chart, type ChartOption } from "@root/components/ui"
import { type MessageKey, segmentOf, t } from "@root/i18n"
import { count, drawnTree, echartsTree, hintTooltip, money, tabLabel, type DrawnNode } from "./labels"
import { Icicle, TabFrame, TreeTable } from "./parts"
import Sel from "./reports-sel"
import { ReportTab } from "@root/generated/contract/presenter/restricted/reports/ReportTab"

export type TreeReportEvents = Pick<TreeReportEmitter, "onRetry">

export function TreeReportScreen(props: { scope: TreeReportState; send: TreeReportEvents }): Element {
  const s = props.scope
  const kind = () => s.kind ?? ReportTab.CATALOG
  const format = (value: number) => (kind() === ReportTab.PETS ? count(value, "pets") : money(value))
  const tree = (): DrawnNode | undefined => (s.tree ? drawnTree(s.tree, format, tabLabel(kind())) : undefined)
  const caption = () => t(`reports.captions.${segmentOf(kind())}` as MessageKey)
  const option = (): ChartOption => {
    const data = (tree()?.children ?? []).map(echartsTree)
    if (kind() === ReportTab.PETS) {
      return {
        tooltip: hintTooltip,
        series: [
          {
            type: "sunburst",
            data,
            radius: ["12%", "95%"],
            sort: undefined,
            label: { rotate: "radial", minAngle: 8, fontSize: 11 },
            itemStyle: { borderColor: "#fff", borderWidth: 1 },
          },
        ],
      }
    }
    return {
      tooltip: hintTooltip,
      series: [
        {
          type: "treemap",
          data,
          roam: false,
          leafDepth: 2,
          breadcrumb: { show: true, bottom: 0 },
          label: { show: true, formatter: "{b}" },
          upperLabel: { show: true, height: 22, color: "#fff" },
          levels: [
            { itemStyle: { borderColor: "#fff", borderWidth: 2, gapWidth: 2 } },
            { itemStyle: { borderColor: "#fff", borderWidth: 1, gapWidth: 1 } },
            { colorSaturation: [0.35, 0.6] },
          ],
        },
      ],
    }
  }
  return (
    <TabFrame tab={s} onRetry={() => props.send.onRetry()}>
      <Card title={caption()} actions={<strong>{tree()?.valueLabel}</strong>}>
        <Show when={kind() !== ReportTab.STOCK}>
          <p class={[Sel.textSecondary, Sel.hint]}>{kind() === ReportTab.PETS ? t("reports.tree.petsHint") : t("reports.tree.treemapHint")}</p>
        </Show>
        <Show when={tree()}>
          {(root) => (
            <Show when={kind() === ReportTab.STOCK} fallback={<Chart option={option()} height={440} ariaLabel={caption()} />}>
              <Icicle root={root()} height={380} />
              <p class={Sel.textSecondary}>{t("reports.tree.icicleHint")}</p>
            </Show>
          )}
        </Show>
      </Card>
      <Show when={tree()}>
        {(root) => (
          <Card title={t("reports.tree.detail")}>
            <TreeTable root={root()} />
          </Card>
        )}
      </Show>
    </TabFrame>
  )
}

export function TreeReportView(props: ViewProps) {
  return <TreeReportScreen {...bridge.bindView(props, TreeReportEmitter)} />
}

// The referrals' tab: the networks of customers as a force graph (none drawn for no one: a force layout over no node
// is ECharts' fragile case), and those who referred the most.
import { For, Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { ReferralsReportEmitter, type ReferralsReportState } from "@root/generated/contract/presenter/restricted/reports/ReferralsReportScope"
import { Card, Chart, cssVar, type ChartOption } from "@root/components/ui"
import { t } from "@root/i18n"
import { count } from "./labels"
import { TabFrame } from "./parts"
import Sel from "./reports-sel"

export type ReferralsReportEvents = Pick<ReferralsReportEmitter, "onRetry">

/** "312 referrals among 540 owners; the graph shows 70 people". */
export const summaryOf = (s: ReferralsReportState) =>
  t("reports.referralsSummary", {
    links: count(s.links, "referrals"),
    nodes: count(s.people, "owners"),
    shown: count(s.shown, "people"),
  })

export function ReferralsReportScreen(props: { scope: ReferralsReportState; send: ReferralsReportEvents }): Element {
  const s = props.scope
  const option = (): ChartOption => {
    const ids = new Set((s.nodes ?? []).map((node) => node.id))
    return {
      tooltip: {
        formatter: (p: { dataType: string; data: { name?: string; referrals?: number } }) =>
          p.dataType === "node" ? t("reports.referrals.node", { name: p.data.name ?? "", count: String(p.data.referrals ?? 0) }) : "",
      },
      series: [
        {
          type: "graph",
          layout: "force",
          roam: true,
          draggable: true,
          force: { repulsion: 90, edgeLength: [30, 80], gravity: 0.08 },
          edgeSymbol: ["none", "arrow"],
          edgeSymbolSize: 6,
          lineStyle: { color: cssVar("--line"), width: 1 },
          label: { show: false },
          emphasis: { focus: "adjacency", label: { show: true } },
          data: (s.nodes ?? []).map((node) => ({
            id: String(node.id),
            name: node.name,
            referrals: node.referrals,
            symbolSize: 6 + Math.sqrt(node.referrals ?? 0) * 6,
            itemStyle: { color: node.referrals ? cssVar("--brand-600") : cssVar("--ink-mute") },
            label: { show: (node.referrals ?? 0) >= 3 },
          })),
          links: (s.nodes ?? []).flatMap((node) =>
            (node.targets ?? []).filter((target) => ids.has(target)).map((target) => ({ source: String(node.id), target: String(target) })),
          ),
        },
      ],
    }
  }
  return (
    <TabFrame tab={s} onRetry={() => props.send.onRetry()}>
      <div class={Sel.reportsGraph}>
        <Card title={t("reports.referrals.who")} actions={<span class={Sel.textSecondary}>{summaryOf(s)}</span>}>
          <Show when={(s.nodes ?? []).length > 0}>
            <Chart option={option()} height={520} ariaLabel={t("reports.referrals.graphAria", { summary: summaryOf(s) })} />
          </Show>
        </Card>
        <Card title={t("reports.referrals.top")}>
          <ol class={Sel.top}>
            <For each={s.top ?? []}>{(top) => <li>{`${top.name}: ${count(top.referrals, "referrals")}`}</li>}</For>
          </ol>
        </Card>
      </div>
    </TabFrame>
  )
}

export function ReferralsReportView(props: ViewProps) {
  return <ReferralsReportScreen {...bridge.bindView(props, ReferralsReportEmitter)} />
}

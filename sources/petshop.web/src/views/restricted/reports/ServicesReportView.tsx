// The services' tab: the done services' revenue by category, service and size (a sunburst and its table), and the
// visits per week, stacked by category.
import { Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { ServicesReportEmitter, type ServicesReportState } from "@root/generated/contract/presenter/restricted/reports/ServicesReportScope"
import { Card, Chart, cssVar, type ChartOption } from "@root/components/ui"
import { formatNumber } from "@root/format"
import { t } from "@root/i18n"
import { categoryLabel } from "../services/labels"
import { dayMonth } from "@root/dates"
import { axisStyle, drawnTree, echartsTree, hintTooltip, money, tabLabel } from "./labels"
import { TabFrame, TreeTable } from "./parts"
import Sel from "./reports-sel"

export type ServicesReportEvents = Pick<ServicesReportEmitter, "onRetry">

export function ServicesReportScreen(props: { scope: ServicesReportState; send: ServicesReportEvents }): Element {
  const s = props.scope
  const revenue = () => (s.revenue ? drawnTree(s.revenue, money, tabLabel("services")) : undefined)
  const sunburst = (): ChartOption => ({
    tooltip: hintTooltip,
    series: [
      {
        type: "sunburst",
        data: (revenue()?.children ?? []).map(echartsTree),
        radius: ["14%", "95%"],
        label: { rotate: "radial", minAngle: 10, fontSize: 11 },
        itemStyle: { borderColor: "#fff", borderWidth: 1 },
      },
    ],
  })
  const weeks = (): ChartOption => ({
    grid: { left: 40, right: 12, top: 36, bottom: 28 },
    legend: { top: 0 },
    tooltip: { trigger: "axis" },
    xAxis: { type: "category", data: (s.weeks ?? []).map((week) => dayMonth(week.week)), ...axisStyle() },
    yAxis: { type: "value", ...axisStyle(), axisLabel: { color: cssVar("--ink-mute"), formatter: (value: number) => formatNumber(value) } },
    series: (s.categories ?? []).map((category, index) => ({
      type: "bar",
      name: categoryLabel(category),
      stack: "total",
      data: (s.weeks ?? []).map((week) => week.counts?.[index] ?? 0),
      barMaxWidth: 28,
    })),
  })
  return (
    <TabFrame tab={s} onRetry={() => props.send.onRetry()}>
      <div class={Sel.pair}>
        <Card title={t("reports.services.revenue")} actions={<strong>{revenue()?.valueLabel}</strong>}>
          <Chart option={sunburst()} height={380} ariaLabel={t("reports.services.revenueAria", { total: revenue()?.valueLabel ?? "" })} />
        </Card>
        <Card title={t("reports.services.weekly")}>
          <Chart option={weeks()} height={380} ariaLabel={t("reports.services.weeklyAria")} />
        </Card>
      </div>
      <Show when={revenue()}>
        {(root) => (
          <Card title={t("reports.tree.detail")}>
            <TreeTable root={root()} />
          </Card>
        )}
      </Show>
    </TabFrame>
  )
}

export function ServicesReportView(props: ViewProps) {
  return <ServicesReportScreen {...bridge.bindView(props, ServicesReportEmitter)} />
}

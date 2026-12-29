// The sales' tab: the revenue by unit and day (a line per unit), by payment method (a ring), and the sellers' ranking
// by revenue or by sales.
import { type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { SalesReportEmitter, type SalesReportState } from "@root/generated/contract/presenter/restricted/reports/SalesReportScope"
import { Card, Chart, cssVar, Segmented, type ChartOption } from "@root/components/ui"
import { formatMoney } from "@root/format"
import { t } from "@root/i18n"
import { dayMonth } from "@root/dates"
import { axisStyle, count, methodLabel, percent, reaisAxis } from "./labels"
import { TabFrame } from "./parts"
import Sel from "./reports-sel"
import { SalesMetric } from "@root/generated/contract/presenter/restricted/reports/SalesMetric"

export type SalesReportEvents = Pick<SalesReportEmitter, "onMetric" | "onRetry">

export function SalesReportScreen(props: { scope: SalesReportState; send: SalesReportEvents }): Element {
  const s = props.scope
  const total = () => s.total ?? 0
  const sellerLabel = (value: number) => (s.metric === SalesMetric.SALES ? count(value, "sales") : formatMoney(value))
  const methodText = (value: number) => `${formatMoney(value)} (${percent(value, total())})`
  const lines = (): ChartOption => ({
    grid: { left: 52, right: 16, top: 36, bottom: 28 },
    legend: { top: 0 },
    tooltip: { trigger: "axis", valueFormatter: (value: number) => formatMoney(Math.round(value * 100)) },
    xAxis: { type: "category", data: (s.days ?? []).map((day) => dayMonth(day.date)), ...axisStyle() },
    yAxis: { type: "value", ...axisStyle(), axisLabel: { color: cssVar("--ink-mute"), formatter: reaisAxis } },
    series: (s.units ?? []).map((unit, index) => ({
      type: "line",
      name: unit.name,
      smooth: true,
      showSymbol: false,
      data: (s.days ?? []).map((day) => (day.values?.[index] ?? 0) / 100),
    })),
  })
  const pie = (): ChartOption => ({
    tooltip: {
      trigger: "item",
      formatter: (p: { dataIndex: number }) => {
        const method = s.methods?.[p.dataIndex]
        return method ? `${methodLabel(method.label)}: ${methodText(method.value ?? 0)}` : ""
      },
    },
    legend: { orient: "vertical", right: 16, top: "middle" },
    series: [
      {
        type: "pie",
        radius: ["45%", "72%"],
        center: ["36%", "50%"],
        label: { show: false },
        data: (s.methods ?? []).map((method) => ({ name: methodLabel(method.label), value: method.value })),
      },
    ],
  })
  const sellers = (): ChartOption => ({
    grid: { left: 140, right: 90, top: 8, bottom: 8 },
    tooltip: {
      trigger: "item",
      formatter: (p: { dataIndex: number }) => {
        const seller = s.sellers?.[p.dataIndex]
        return seller ? `${seller.label}: ${sellerLabel(seller.value ?? 0)}` : ""
      },
    },
    xAxis: { type: "value", show: false },
    yAxis: { type: "category", inverse: true, data: (s.sellers ?? []).map((x) => x.label), axisTick: { show: false }, ...axisStyle() },
    series: [
      {
        type: "bar",
        data: (s.sellers ?? []).map((x) => x.value),
        barMaxWidth: 18,
        itemStyle: { color: cssVar("--brand-600"), borderRadius: [0, 3, 3, 0] },
        label: { show: true, position: "right", formatter: (p: { value: number }) => sellerLabel(p.value) },
      },
    ],
  })
  return (
    <TabFrame tab={s} onRetry={() => props.send.onRetry()}>
      <Card title={t("reports.sales.byUnit")} actions={<strong>{formatMoney(total())}</strong>}>
        <Chart option={lines()} height={300} ariaLabel={t("reports.sales.byUnitAria", { total: formatMoney(total()) })} />
      </Card>
      <div class={Sel.pair}>
        <Card title={t("reports.sales.methods")}>
          <Chart option={pie()} height={260} ariaLabel={t("reports.sales.methodsAria")} />
        </Card>
        <Card
          title={t("reports.sales.sellers")}
          actions={
            <Segmented
              ariaLabel={t("reports.sales.metric")}
              options={[
                { value: SalesMetric.REVENUE, label: t("reports.sales.revenue") },
                { value: SalesMetric.SALES, label: t("reports.sales.count") },
              ]}
              value={s.metric ?? SalesMetric.REVENUE}
              onChange={(value) => props.send.onMetric(value)}
            />
          }
        >
          <Chart
            option={sellers()}
            height={Math.max(200, (s.sellers?.length ?? 0) * 30 + 20)}
            ariaLabel={t("reports.sales.sellersAria")}
          />
        </Card>
      </div>
    </TabFrame>
  )
}

export function SalesReportView(props: ViewProps) {
  return <SalesReportScreen {...bridge.bindView(props, SalesReportEmitter)} />
}

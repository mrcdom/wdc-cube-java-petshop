// The units' tab: the customers or the revenue per state, on the map of Brazil (IBGE's mesh, public data), and the
// states' table.
import { For, Show, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { UnitsReportEmitter, type UnitsReportState } from "@root/generated/contract/presenter/restricted/reports/UnitsReportScope"
import type { StateRow } from "@root/generated/contract/presenter/restricted/reports/StateRow"
import { Card, Chart, cssVar, loadMap, Segmented, type ChartOption } from "@root/components/ui"
import { formatMoney, formatNumber } from "@root/format"
import { t } from "@root/i18n"
import { TabFrame } from "./parts"
import Sel from "./reports-sel"
import { MapMetric } from "@root/generated/contract/presenter/restricted/reports/MapMetric"

export type UnitsReportEvents = Pick<UnitsReportEmitter, "onMetric" | "onRetry">

const MAP_URL = `${import.meta.env.BASE_URL}maps/br-uf.json`

export function UnitsReportScreen(props: { scope: UnitsReportState; send: UnitsReportEvents }): Element {
  const s = props.scope
  const [mapReady, setMapReady] = createSignal(false)
  const [mapError, setMapError] = createSignal("")
  loadMap("BR", MAP_URL).then(
    () => setMapReady(true),
    (caught: unknown) => setMapError(t("reports.units.mapError", { error: String(caught) })),
  )
  const customers = () => s.metric === MapMetric.CUSTOMERS
  const valueOf = (row: StateRow) => (customers() ? (row.customers ?? 0) : (row.revenue ?? 0))
  const labelOf = (row: StateRow) =>
    customers() ? t("reports.units.owners", { count: formatNumber(row.customers) }) : formatMoney(row.revenue)
  const metricLabel = () => (customers() ? t("reports.units.customers") : t("reports.units.revenueInPeriod"))
  const option = (): ChartOption => {
    const byState = new Map((s.states ?? []).map((row) => [row.state, row]))
    return {
      tooltip: {
        trigger: "item",
        formatter: (p: { name: string }) => {
          const row = byState.get(p.name)
          return row ? `${row.state}: ${labelOf(row)}` : t("reports.units.noUnit", { name: p.name })
        },
      },
      visualMap: {
        min: 0,
        max: Math.max(1, ...(s.states ?? []).map(valueOf)),
        left: 8,
        bottom: 8,
        calculable: false,
        text: [t("reports.units.higher"), t("reports.units.lower")],
        inRange: { color: [cssVar("--brand-100"), cssVar("--brand-700")] },
        formatter: (value: number) =>
          customers()
            ? formatNumber(Math.round(value))
            : t("reports.moneyThousands", { value: formatNumber(Math.round(value / 100000)) }),
      },
      series: [
        {
          type: "map",
          map: "BR",
          roam: true,
          zoom: 1.15,
          label: { show: true, fontSize: 9, color: cssVar("--ink-soft") },
          itemStyle: { areaColor: cssVar("--surface-3"), borderColor: cssVar("--surface") },
          emphasis: { label: { show: true, fontWeight: "bold" }, itemStyle: { areaColor: cssVar("--warn") } },
          data: (s.states ?? []).map((row) => ({ name: row.state, value: valueOf(row) })),
        },
      ],
    }
  }
  return (
    <TabFrame tab={s} onRetry={() => props.send.onRetry()}>
      <div class={Sel.pair}>
        <Card
          title={t("reports.units.map")}
          actions={
            <Segmented
              ariaLabel={t("reports.units.mapMetric")}
              options={[
                { value: MapMetric.REVENUE, label: t("reports.units.revenue") },
                { value: MapMetric.CUSTOMERS, label: t("reports.units.ownersColumn") },
              ]}
              value={s.metric ?? MapMetric.REVENUE}
              onChange={(value) => props.send.onMetric(value)}
            />
          }
        >
          <Show
            when={mapReady()}
            fallback={<p class={mapError() ? Sel.formError : Sel.textSecondary}>{mapError() || t("reports.units.loadingMap")}</p>}
          >
            <Chart option={option()} height={460} ariaLabel={t("reports.units.mapAria", { metric: metricLabel() })} />
          </Show>
          <p class={[Sel.textSecondary, Sel.tileLegend]}>{t("reports.units.legend", { metric: metricLabel() })}</p>
        </Card>
        <Card title={t("reports.units.states")}>
          <table class={Sel.table}>
            <thead>
              <tr>
                <th>{t("reports.units.state")}</th>
                <th class={Sel.num}>{t("reports.units.ownersColumn")}</th>
                <th class={Sel.num}>{t("reports.units.revenue")}</th>
              </tr>
            </thead>
            <tbody>
              <For each={[...(s.states ?? [])].sort((a, b) => valueOf(b) - valueOf(a))}>
                {(row) => (
                  <tr>
                    <td>{row.state}</td>
                    <td class={Sel.num}>{formatNumber(row.customers)}</td>
                    <td class={Sel.num}>{formatMoney(row.revenue)}</td>
                  </tr>
                )}
              </For>
            </tbody>
          </table>
        </Card>
      </div>
    </TabFrame>
  )
}

export function UnitsReportView(props: ViewProps) {
  return <UnitsReportScreen {...bridge.bindView(props, UnitsReportEmitter)} />
}

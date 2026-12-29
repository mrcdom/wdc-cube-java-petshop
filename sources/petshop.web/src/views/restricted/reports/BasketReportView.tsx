// The basket's tab: a product at the center and those sold with it around it, the thicker the line the more lines
// they shared; a product clicked goes to the center.
import { type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { BasketReportEmitter, type BasketReportState } from "@root/generated/contract/presenter/restricted/reports/BasketReportScope"
import { Card, Chart, CHART_COLORS, cssVar, type ChartOption } from "@root/components/ui"
import { t } from "@root/i18n"
import { TabFrame } from "./parts"
import Sel from "./reports-sel"

export type BasketReportEvents = Pick<BasketReportEmitter, "onCenter" | "onRetry">

/** A product's label in the graph: its first four words. */
export const shortName = (name: string | undefined) => (name ?? "").split(" ").slice(0, 4).join(" ")

export function BasketReportScreen(props: { scope: BasketReportState; send: BasketReportEvents }): Element {
  const s = props.scope
  const center = () => (s.nodes ?? []).find((node) => node.center)
  const option = (): ChartOption => {
    const others = (s.nodes ?? []).filter((node) => !node.center)
    const middle = center()
    const max = Math.max(1, ...others.map((node) => node.weight ?? 0))
    const R = 180
    return {
      tooltip: {
        formatter: (p: { dataType: string; data: { name?: string; weight?: number; center?: boolean } }) => {
          if (p.dataType !== "node") return ""
          return p.data.center
            ? (p.data.name ?? "")
            : t("reports.basket.together", { name: p.data.name ?? "", count: String(p.data.weight ?? 0) })
        },
      },
      series: [
        {
          type: "graph",
          layout: "none",
          roam: true,
          label: { show: true, position: "right", fontSize: 11, formatter: (p: { data: { shortName?: string } }) => p.data.shortName ?? "" },
          lineStyle: { color: cssVar("--brand-600"), opacity: 0.5, curveness: 0 },
          data: [
            ...(middle
              ? [
                  {
                    id: String(middle.id),
                    name: middle.name,
                    shortName: shortName(middle.name),
                    center: true,
                    x: 0,
                    y: 0,
                    symbolSize: 34,
                    itemStyle: { color: cssVar("--brand-800") },
                    label: { position: "bottom", fontWeight: 700 },
                  },
                ]
              : []),
            ...others.map((node, index) => {
              const angle = (2 * Math.PI * index) / Math.max(1, others.length)
              return {
                id: String(node.id),
                name: node.name,
                shortName: shortName(node.name),
                weight: node.weight,
                x: Math.cos(angle) * R,
                y: Math.sin(angle) * R,
                symbolSize: 10 + ((node.weight ?? 0) / max) * 18,
                itemStyle: { color: CHART_COLORS[index % CHART_COLORS.length] },
                label: { position: Math.cos(angle) >= 0 ? "right" : "left" },
              }
            }),
          ],
          links: middle
            ? others.map((node) => ({
                source: String(middle.id),
                target: String(node.id),
                lineStyle: { width: 1 + ((node.weight ?? 0) / max) * 6 },
              }))
            : [],
        },
      ],
    }
  }
  return (
    <TabFrame tab={s} onRetry={() => props.send.onRetry()}>
      <Card
        title={s.centerName ? t("reports.basket.withCenter", { name: s.centerName }) : t("reports.tabs.basket")}
        actions={<span class={Sel.textSecondary}>{t("reports.basket.hint")}</span>}
      >
        <Chart
          option={option()}
          height={520}
          ariaLabel={t("reports.basket.aria", { name: s.centerName ?? "" })}
          onClick={(p) => {
            const id = Number((p.data as { id?: string } | undefined)?.id)
            if (id && id !== center()?.id) props.send.onCenter(id)
          }}
        />
      </Card>
    </TabFrame>
  )
}

export function BasketReportView(props: ViewProps) {
  return <BasketReportScreen {...bridge.bindView(props, BasketReportEmitter)} />
}

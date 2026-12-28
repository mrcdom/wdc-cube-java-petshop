// The reports' words and figures: the tabs, a node's name and value, a share, a count, a day, and the charts' axes.
import type { ChartNode } from "@root/generated/contract/presenter/restricted/reports/ChartNode"
import { cssVar } from "@root/components/ui"
import { formatMoney, formatNumber } from "@root/format"
import { LANGUAGE, type MessageKey, segmentOf, t } from "@root/i18n"
import { categoryLabel, sizeLabel } from "../services/labels"
import { ReportNodeKind } from "@root/generated/contract/br/com/wdc/petshop/api/report/ReportNodeKind"

/** The text of `prefix.<segment of code>`, or the code itself. */
function wordOf(prefix: string, code: string | undefined): string {
  if (!code) return ""
  const key = `${prefix}.${segmentOf(code)}` as MessageKey
  const text = t(key)
  return text === key ? code : text
}

/** A tab: "Sales", "Units", … */
export const tabLabel = (tab: string) => wordOf("reports.tabs", tab)

/** A payment method: CASH, PIX, … */
export const methodLabel = (code: string | undefined) => wordOf("receipt.methods", code)

/** A count with its noun in the language's plural. */
export const count = (n: number | undefined, what: "sales" | "pets" | "referrals" | "owners" | "people") =>
  t(`reports.count.${what}`, { count: String(n ?? 0) })

/** "18%" of a part of a total. */
export const percent = (part: number, total: number) => (total ? `${Math.round((part / total) * 100)}%` : "0%")

const dayMonthFormat = new Intl.DateTimeFormat(LANGUAGE, { day: "2-digit", month: "2-digit" })

/** "04/12" of a `YYYY-MM-DD`, the language's way. */
export function dayMonth(iso: string | undefined): string {
  if (!iso) return ""
  const [y, m, d] = iso.split("-").map(Number) as [number, number, number]
  return dayMonthFormat.format(new Date(y, m - 1, d, 12))
}

/** A node's name: the root's is the tab's, a service category's and a size's are worded, a top category says its customers. */
export function nodeName(node: ChartNode, rootName = ""): string {
  switch (node.kind) {
    case ReportNodeKind.ROOT:
      return rootName
    case ReportNodeKind.SERVICE_CATEGORY:
      return categoryLabel(node.name)
    case ReportNodeKind.SIZE:
      return sizeLabel(node.name)
    default:
      return node.customers != null ? `${node.name} · ${count(node.customers, "owners")}` : (node.name ?? "")
  }
}

/** A tree ready to draw: each node's name, value, share of the whole and hint. */
export type DrawnNode = {
  id: string
  name: string
  value: number
  valueLabel: string
  shareLabel: string
  hint: string
  children: DrawnNode[]
}

/** The tree with its words: `format` writes a value, `rootName` names the root. */
export function drawnTree(node: ChartNode, format: (value: number) => string, rootName: string, total = node.value ?? 0): DrawnNode {
  const name = nodeName(node, rootName)
  const value = node.value ?? 0
  return {
    id: node.id ?? "",
    name,
    value,
    valueLabel: format(value),
    shareLabel: percent(value, total),
    hint: `${name}: ${format(value)} (${percent(value, total)})`,
    children: (node.children ?? []).map((child) => drawnTree(child, format, rootName, total)),
  }
}

/** Money, the trees' default value. */
export const money = (cents: number) => formatMoney(cents)

/** The node as ECharts treemap or sunburst data, its hint ready. */
export function echartsTree(node: DrawnNode): Record<string, unknown> {
  return {
    name: node.name,
    value: node.value,
    hint: node.hint,
    children: node.children.length ? node.children.map(echartsTree) : undefined,
  }
}

export const hintTooltip = { formatter: (p: { data?: { hint?: string } }) => p.data?.hint ?? "" }

export const axisStyle = () => ({
  axisLabel: { color: cssVar("--ink-mute") },
  axisLine: { lineStyle: { color: cssVar("--line") } },
  splitLine: { lineStyle: { color: cssVar("--line-soft") } },
})

/** An axis's value in reais: "12 mil" past a thousand. */
export const reaisAxis = (value: number) =>
  value >= 1000 ? t("reports.thousands", { value: formatNumber(value / 1000) }) : formatNumber(value)

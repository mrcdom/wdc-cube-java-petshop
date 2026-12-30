import { describe, expect, test } from "vitest"
import type { ReportsState } from "@root/generated/contract/presenter/restricted/reports/ReportsScope"
import type { ChartNode } from "@root/generated/contract/presenter/restricted/reports/ChartNode"
import { type ReportsEvents, ReportsScreen } from "@root/views/restricted/reports/ReportsView"
import { type SalesReportEvents, SalesReportScreen } from "@root/views/restricted/reports/SalesReportView"
import { type TreeReportEvents, TreeReportScreen } from "@root/views/restricted/reports/TreeReportView"
import { type ReferralsReportEvents, ReferralsReportScreen, summaryOf } from "@root/views/restricted/reports/ReferralsReportView"
import { shortName } from "@root/views/restricted/reports/BasketReportView"
import { dayMonth } from "@root/dates"
import { count, drawnTree, methodLabel, money, nodeName, percent } from "@root/views/restricted/reports/labels"
import { categoryLabel, sizeLabel } from "@root/views/restricted/services/labels"
import { t } from "@root/i18n"
import { button, childViews, click, draw, field, recorder } from "./support"
import ReportsSel from "@root/views/restricted/reports/reports-sel"
import { ReportNodeKind } from "@root/generated/contract/br/com/wdc/petshop/api/report/ReportNodeKind"
import { ReportTab } from "@root/generated/contract/presenter/restricted/reports/ReportTab"
import { SalesMetric } from "@root/generated/contract/presenter/restricted/reports/SalesMetric"

const TREE: ChartNode = {
  id: "root",
  kind: ReportNodeKind.ROOT,
  name: "",
  value: 10000,
  children: [
    {
      id: "c1",
      kind: ReportNodeKind.CATEGORY,
      name: "Rações",
      value: 7500,
      customers: 12,
      children: [{ id: "p9", kind: ReportNodeKind.PRODUCT, name: "Ração Premium", value: 7500, children: [] }],
    },
    { id: "c2", kind: ReportNodeKind.CATEGORY, name: "Brinquedos", value: 2500, children: [] },
  ],
}

describe("the reports' words", () => {
  test("name the nodes, the methods, the shares and the days", () => {
    expect(nodeName({ kind: ReportNodeKind.ROOT }, "Catalog")).toBe("Catalog")
    expect(nodeName({ kind: ReportNodeKind.SERVICE_CATEGORY, name: "BATH_GROOMING" })).toBe(categoryLabel("BATH_GROOMING"))
    expect(nodeName({ kind: ReportNodeKind.SIZE, name: "XL" })).toBe(sizeLabel("XL"))
    expect(nodeName({ kind: ReportNodeKind.CATEGORY, name: "Rações", customers: 12 })).toBe(`Rações · ${count(12, "owners")}`)
    expect(methodLabel("ON_ACCOUNT")).toBe(t("receipt.methods.onAccount"))
    expect(percent(25, 100)).toBe("25%")
    expect(percent(1, 0)).toBe("0%")
    expect(dayMonth("2027-01-04")).toMatch(/04|01/)
    expect(shortName("Ração Premium Cães Adultos 15 kg")).toBe("Ração Premium Cães Adultos")
    const drawn = drawnTree(TREE, money, "Catalog")
    expect(drawn.children[0]!.shareLabel).toBe("75%")
    expect(drawn.children[0]!.children[0]!.hint).toContain("Ração Premium")
  })
})

describe("the reports' screen", () => {
  test("draws the period picker and the tab on show, and sends a tab", () => {
    const { send, sent } = recorder<ReportsEvents>()
    const children = childViews()
    const state: ReportsState = { tab: ReportTab.SALES, periodPickerViewId: "p-1", bodyViewId: "b-1", unitName: "São Paulo" }
    const host = draw(() => <ReportsScreen scope={state} send={send} draw={children.draw} />)
    expect(children.drawn.map((each) => each.vsid)).toEqual(["p-1", "b-1"])
    expect(host.textContent).toContain("São Paulo")
    click(host.querySelector(`[role=tab]:nth-child(2)`))
    expect(sent).toEqual([{ event: "onSelectTab", args: [ReportTab.UNITS] }])
  })

  test("a tab waits for its first load, and says why one failed", () => {
    const { send, sent } = recorder<SalesReportEvents>()
    const waiting = draw(() => <SalesReportScreen scope={{ loading: true, ready: false }} send={send} />)
    expect(waiting.textContent).toContain(t("reports.loading"))
    const failed = draw(() => (
      <SalesReportScreen
        scope={{ loading: false, ready: false, error: { code: 1, message: { key: "reports.loadFailed", args: {} } } }}
        send={send}
      />
    ))
    expect(failed.textContent).toContain(t("reports.loadFailed"))
    click(button(failed, t("reports.retry")))
    expect(sent).toEqual([{ event: "onRetry", args: [] }])
  })

  test("the sales' tab switches the sellers' metric", () => {
    const { send, sent } = recorder<SalesReportEvents>()
    const host = draw(() => (
      <SalesReportScreen
        scope={{ loading: false, ready: true, metric: SalesMetric.REVENUE, total: 12345, units: [], days: [], methods: [], sellers: [] }}
        send={send}
      />
    ))
    expect(host.textContent).toContain(money(12345))
    click(field(host, t("reports.sales.count")))
    expect(sent).toEqual([{ event: "onMetric", args: [SalesMetric.SALES] }])
  })

  test("a tree's tab shows its caption, total and table", () => {
    const { send } = recorder<TreeReportEvents>()
    const host = draw(() => <TreeReportScreen scope={{ loading: false, ready: true, kind: ReportTab.STOCK, tree: TREE }} send={send} />)
    expect(host.textContent).toContain(t("reports.captions.stock"))
    expect(host.textContent).toContain(money(10000))
    expect(host.querySelector(`.${ReportsSel.treeTable}`)?.textContent).toContain("Brinquedos")
    expect(host.querySelector(`svg.${ReportsSel.icicle}`)).not.toBeNull()
  })

  test("the referrals' tab sums the network and lists who referred the most", () => {
    const state = {
      loading: false,
      ready: true,
      links: 3,
      people: 4,
      shown: 4,
      nodes: [],
      top: [{ name: "Ana Souza", referrals: 2 }],
    }
    expect(summaryOf(state)).toContain(count(3, "referrals"))
    const host = draw(() => <ReferralsReportScreen scope={state} send={recorder<ReferralsReportEvents>().send} />)
    expect(host.querySelector(`.${ReportsSel.top}`)?.textContent).toBe(`Ana Souza: ${count(2, "referrals")}`)
    // no one in the network: no graph
    expect(host.querySelector(`[aria-label="${t("reports.referrals.graphAria", { summary: summaryOf(state) })}"]`)).toBeNull()
  })
})

// The reports: the period picker, a tab per report, and the tab on show (its own view).
import { type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { ReportsEmitter, type ReportsState } from "@root/generated/contract/presenter/restricted/reports/ReportsScope"
import { PageHeader, TabBar } from "@root/components/ui"
import { t } from "@root/i18n"
import { type Draw, drawView } from "../../draw"
import { tabLabel } from "./labels"
import Sel from "./reports-sel"

export type ReportsEvents = Pick<ReportsEmitter, "onSelectTab">

/** The tabs, in the bar's order. */
export const TABS = ["sales", "units", "services", "pets", "catalog", "top", "stock", "referrals", "basket"]

export function ReportsScreen(props: { scope: ReportsState; send: ReportsEvents; draw: Draw }): Element {
  const s = props.scope
  return (
    <div class={Sel.reports}>
      <PageHeader title={t("reports.title")} subtitle={s.unitName}>
        <div class={Sel.period}>{props.draw(s.periodPickerViewId)}</div>
      </PageHeader>
      <TabBar
        ariaLabel={t("reports.title")}
        tabs={TABS.map((tab) => ({ value: tab, label: tabLabel(tab) }))}
        value={s.tab ?? "sales"}
        onChange={(tab) => props.send.onSelectTab(tab)}
      />
      <div class={Sel.body}>{props.draw(s.bodyViewId)}</div>
    </div>
  )
}

export function ReportsView(props: ViewProps) {
  return <ReportsScreen {...bridge.bindView(props, ReportsEmitter)} draw={drawView} />
}

import { describe, expect, test } from "vitest"
import { type DashboardEvents, DashboardScreen } from "@root/views/restricted/dashboard/DashboardView"
import {
  type AlertsCardEvents,
  AlertsCardScreen,
  type GoalCardEvents,
  GoalCardScreen,
  type ScheduleCardEvents,
  ScheduleCardScreen,
  ratioLabel,
  whenOf,
} from "@root/views/restricted/dashboard/cards"
import { cardLabel } from "@root/views/restricted/dashboard/parts"
import { formatMoney } from "@root/format"
import { t } from "@root/i18n"
import { button, childViews, click, draw, recorder } from "./support"
import DashboardSel from "@root/views/restricted/dashboard/dashboard-sel"
import { DashboardCardKind } from "@root/generated/contract/presenter/restricted/dashboard/DashboardCardKind"

describe("the dashboard", () => {
  test("draws its cards, offers the hidden ones and the reset", () => {
    const { send, sent } = recorder<DashboardEvents>()
    const children = childViews()
    const host = draw(() => (
      <DashboardScreen
        scope={{ date: "2027-01-04", periodPickerViewId: "p-1", cardsViewIds: ["c-1", "c-2"], hidden: [DashboardCardKind.GOALS], isDefault: false }}
        send={send}
        draw={children.draw}
      />
    ))
    expect(children.drawn.map((each) => each.vsid)).toEqual(["p-1", "c-1", "c-2"])
    click(button(host, t("dashboard.resetCards")))
    expect(sent).toEqual([{ event: "onResetCards", args: [] }])
    expect(cardLabel(DashboardCardKind.GOALS)).toBe(t("dashboard.cards.goals"))
  })

  test("words a next visit's time and the goal", () => {
    expect(whenOf("2027-01-04T09:30", "2027-01-04")).toBe("09:30")
    expect(whenOf("2027-01-05T09:30", "2027-01-04")).toContain("09:30")
    expect(ratioLabel(1000, 680)).toBe(t("dashboard.goal.ofGoal", { percent: "68" }))
    expect(ratioLabel(1000, 1120)).toBe(t("dashboard.goal.reached", { percent: "112" }))
  })

  test("a card's frame arranges the stack; the schedule's opens a visit", () => {
    const { send, sent } = recorder<ScheduleCardEvents>()
    const host = draw(() => (
      <ScheduleCardScreen
        scope={{
          first: true,
          last: false,
          loading: false,
          today: "2027-01-04",
          total: 3,
          occupancy: 0.5,
          next: [{ id: 7, start: "2027-01-04T10:00", petName: "Rex", customerName: "Maria", serviceNames: ["Banho"], professionalName: "Sandra" }],
        }}
        send={send}
      />
    ))
    const up = host.querySelector<HTMLButtonElement>(`[aria-label="${t("dashboard.moveUp", { title: cardLabel(DashboardCardKind.SCHEDULE) })}"]`)!
    expect(up.disabled).toBe(true)
    click(host.querySelector(`[aria-label="${t("dashboard.moveDown", { title: cardLabel(DashboardCardKind.SCHEDULE) })}"]`))
    click(host.querySelector(`.${DashboardSel.nextItem}`))
    expect(sent).toEqual([
      { event: "onMoveDown", args: [] },
      { event: "onOpenVisit", args: [7] },
    ])
  })

  test("the goal's ring and the alerts", () => {
    const goal = draw(() => (
      <GoalCardScreen scope={{ loading: false, monthly: 100000, achieved: 25000 }} send={recorder<GoalCardEvents>().send} />
    ))
    expect(goal.textContent).toContain(t("dashboard.goal.remaining", { money: formatMoney(75000) }))
    const { send, sent } = recorder<AlertsCardEvents>()
    const clear = draw(() => <AlertsCardScreen scope={{ loading: false, lowStock: 0, expiring: 0 }} send={send} />)
    expect(clear.textContent).toContain(t("dashboard.alerts.ok"))
    click(button(clear, t("dashboard.alerts.open")))
    expect(sent).toEqual([{ event: "onOpenStock", args: [] }])
  })
})

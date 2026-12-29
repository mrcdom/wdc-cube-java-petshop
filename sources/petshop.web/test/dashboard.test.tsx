import { flush } from "solid-js"
import { describe, expect, test, vi } from "vitest"
import { type DashboardEvents, DashboardScreen } from "@root/views/restricted/dashboard/DashboardView"
import {
  type AlertsCardEvents,
  AlertsCardScreen,
  type CampaignsCardEvents,
  CampaignsCardScreen,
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
import { button, childViews, click, day, draw, recorder } from "./support"
import DashboardSel from "@root/views/restricted/dashboard/dashboard-sel"
import { DashboardCardKind } from "@root/generated/contract/presenter/restricted/dashboard/DashboardCardKind"

describe("the dashboard", () => {
  test("draws its cards, offers the hidden ones and the reset", () => {
    const { send, sent } = recorder<DashboardEvents>()
    const children = childViews()
    const host = draw(() => (
      <DashboardScreen
        scope={{ date: day("2027-01-04"), periodPickerViewId: "p-1", cardsViewIds: ["c-1", "c-2"], hidden: [DashboardCardKind.GOALS], isDefault: false }}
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
          today: day("2027-01-04"),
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

describe("the campaigns' banners", () => {
  const BANNERS = { banners: [{ id: 1, title: "Vacinas" }, { id: 2, title: "Banho" }] }
  const shown = (host: HTMLElement) => host.querySelector(`.${DashboardSel.carouselOn}`)?.textContent

  test("turn by themselves, stop while the pointer or the focus is on them, and the button stops them", () => {
    vi.useFakeTimers()
    try {
      const { send, sent } = recorder<CampaignsCardEvents>()
      const host = draw(() => <CampaignsCardScreen scope={BANNERS} send={send} />)
      const carousel = host.querySelector(`.${DashboardSel.carousel}`) as HTMLElement
      expect(shown(host)).toBe("Vacinas")
      vi.advanceTimersByTime(5000)
      flush()
      expect(shown(host)).toBe("Banho")

      carousel.dispatchEvent(new MouseEvent("mouseenter"))
      flush()
      vi.advanceTimersByTime(5000)
      flush()
      expect(shown(host)).toBe("Banho")
      carousel.dispatchEvent(new MouseEvent("mouseleave"))

      // the focus entering stops them; the button turns them again
      ;(host.querySelector(`.${DashboardSel.carouselOn}`) as HTMLElement).focus()
      flush()
      const play = host.querySelector(`[aria-label="${t("dashboard.campaigns.play")}"]`) as HTMLButtonElement
      expect(play).not.toBeNull()
      vi.advanceTimersByTime(10000)
      flush()
      expect(shown(host)).toBe("Banho")
      play.focus()
      click(play)
      vi.advanceTimersByTime(5000)
      flush()
      expect(shown(host)).toBe("Vacinas")
      click(host.querySelector(`[aria-label="${t("dashboard.campaigns.pause")}"]`))
      vi.advanceTimersByTime(10000)
      flush()
      expect(shown(host)).toBe("Vacinas")
      expect(host.querySelector("[aria-live]")?.getAttribute("aria-live")).toBe("polite")

      click(host.querySelector(`[aria-label="${t("dashboard.campaigns.show", { title: "Banho" })}"]`))
      expect(shown(host)).toBe("Banho")
      click(host.querySelector(`.${DashboardSel.carouselOn}`))
      expect(sent).toEqual([{ event: "onOpenCampaign", args: [2] }])
    } finally {
      vi.useRealTimers()
    }
  })
})

import { describe, expect, test } from "vitest"
import type { ScheduleState } from "@root/generated/contract/presenter/restricted/schedule/ScheduleScope"
import type { ScheduleNewState } from "@root/generated/contract/presenter/restricted/schedule/newvisit/ScheduleNewScope"
import type { ScheduleVisitState } from "@root/generated/contract/presenter/restricted/schedule/visit/ScheduleVisitScope"
import type { Card } from "@root/generated/contract/presenter/restricted/schedule/Card"
import { type ScheduleEvents, ScheduleScreen, captionOf, summaryOf } from "@root/views/restricted/schedule/ScheduleView"
import {
  type ScheduleNewEvents,
  ScheduleNewScreen,
  servicesSummaryOf,
  summaryRowsOf,
} from "@root/views/restricted/schedule/ScheduleNewView"
import { type ScheduleVisitEvents, ScheduleVisitScreen, whenLabelOf } from "@root/views/restricted/schedule/ScheduleVisitView"
import { addDays, weekDays } from "@root/dates"
import { statusLabel, weekLabel } from "@root/views/restricted/schedule/labels"
import { formatMoney } from "@root/format"
import { t } from "@root/i18n"
import { button, childViews, click, day, draw, field, recorder, scoped, type } from "./support"
import ScheduleSel from "@root/views/restricted/schedule/schedule-sel"
import GlobalSel from "@root/global-sel"
import { ScheduleSpan } from "@root/generated/contract/presenter/restricted/schedule/ScheduleSpan"

const CARD: Card = {
  id: 7,
  petId: 3,
  petName: "Rex",
  customerName: "Maria Souza",
  professionalName: "Natália Campos",
  serviceNames: ["Consulta"],
  start: "2027-01-11T09:00",
  end: "2027-01-11T09:30",
  startMinute: 540,
  endMinute: 570,
  lane: 0,
  lanes: 1,
  status: "SCHEDULED",
  color: "#e0803a",
  price: 15000,
  notes: "",
  movable: true,
  steps: ["CONFIRMED", "IN_PROGRESS", "CANCELLED"],
}

const SCHEDULE: ScheduleState = {
  today: day("2027-01-11"),
  view: ScheduleSpan.DAY,
  dayStart: 480,
  dayEnd: 1080,
  columns: [
    {
      id: "p14",
      title: "Natália Campos",
      profile: "VETERINARIAN",
      day: "2027-01-11",
      professionalId: 14,
      today: false,
      closed: false,
      guests: 0,
      cards: [CARD],
    },
  ],
  lodging: [],
  reminders: [{ ...CARD, id: 8, petName: "Mia" }],
  remindersOpen: true,
  professionals: [{ id: 14, name: "Natália Campos", profile: "VETERINARIAN" }],
  kinds: [{ id: "CONSULTATION", color: "#e0803a" }],
  canFilterProfessional: true,
  canCreate: true,
  total: 1,
  cancelled: 2,
}

describe("the schedule", () => {
  test("words the days, the weeks and the columns", () => {
    expect(weekDays("2027-01-13")[0]).toBe("2027-01-11")
    expect(weekDays("2027-01-17")[6]).toBe("2027-01-17")
    expect(addDays("2026-12-31", 1)).toBe("2027-01-01")
    // the week as the language writes a range: from Monday to Sunday, the year once
    const week = weekLabel("2026-12-02")
    expect(week).toMatch(/30\D[\s\S]*\b6\b/)
    expect(week.match(/2026/g)).toHaveLength(1)
    expect(summaryOf(SCHEDULE)).toBe(`${t("schedule.visits", { count: "1" })} · ${t("schedule.cancelled", { count: "2" })}`)
    expect(captionOf({ closed: true })).toBe(t("schedule.closedTitle"))
    expect(captionOf({ guests: 2 })).toBe(t("schedule.guests", { count: "2" }))
    expect(statusLabel("IN_PROGRESS")).toBe(t("schedule.status.inProgress"))
  })

  test("draws the cards in their places, and sends the gestures", () => {
    const { send, sent } = recorder<ScheduleEvents>()
    const host = draw(() => <ScheduleScreen scope={SCHEDULE} send={send} />)
    const card = host.querySelector<HTMLElement>(`.${ScheduleSel.agendaCol} .${ScheduleSel.visit}`)!
    expect(card.style.top).toBe(`${(540 - 480) * 1.2}px`)
    expect(card.textContent).toContain("Rex")
    expect(host.querySelector(`.${ScheduleSel.agendaColHead}`)?.textContent).toContain("Natália Campos")
    expect(host.querySelector(`.${ScheduleSel.reminders}`)?.textContent).toContain("Mia")
    click(card.querySelector(`.${ScheduleSel.visitOpen}`))
    click(button(host, t("schedule.bar.today")))
    click(field(host, t("schedule.bar.weekView")))
    click(button(host, t("schedule.remindersPanel.confirm")))
    click(button(host, t("schedule.bar.newVisit")))
    expect(sent).toEqual([
      { event: "onOpen", args: [7] },
      { event: "onToday", args: [] },
      { event: "onPickView", args: [ScheduleSpan.WEEK] },
      { event: "onAdvance", args: [8, "CONFIRMED"] },
      { event: "onNew", args: [] },
    ])
  })

  test("says why a load failed, and why a change was refused", () => {
    const { send, sent } = recorder<ScheduleEvents>()
    const host = draw(() => (
      <ScheduleScreen
        scope={{
          ...SCHEDULE,
          error: { code: 1, message: { key: "schedule.loadFailed", args: {} } },
          notice: { key: "schedule.moveFailed", args: {} },
        }}
        send={send}
      />
    ))
    expect(host.textContent).toContain(t("schedule.loadFailed"))
    expect(host.querySelector(`.${GlobalSel.notice}[role=alert]`)?.textContent).toContain(t("schedule.moveFailed"))
    click(button(host, t("schedule.retry")))
    expect(sent).toEqual([{ event: "onRefresh", args: [] }])
  })
})

const WIZARD: ScheduleNewState = {
  step: 3,
  reachable: 3,
  customerPickerViewId: "picker-1",
  customer: 5,
  customerName: "Maria Souza",
  customerPhone: "11912345678",
  pets: [{ id: 3, name: "Rex", sex: "M", speciesId: "dog", speciesName: "Cão", breedName: "Vira-lata", size: "M" }],
  pet: 3,
  serviceChoices: [
    { id: 1, name: "Consulta", category: "CONSULTATION", minutes: 30, price: 15000 },
    { id: 2, name: "Banho", category: "BATH", minutes: 60, price: 6000 },
  ],
  services: [1, 2],
  mixedTeams: ["VETERINARIAN", "GROOMER"],
  date: day("2027-01-11"),
  today: day("2027-01-04"),
  slotGroups: [{ professionalId: 14, professionalName: "Natália Campos", starts: ["2027-01-11T09:00", "2027-01-11T09:15"] }],
  start: "2027-01-11T09:00",
  end: "2027-01-11T09:30",
  professional: 14,
  professionalName: "Natália Campos",
  notes: "",
}

describe("the new booking", () => {
  test("sums the services and the confirmation", () => {
    expect(servicesSummaryOf(WIZARD)).toContain(formatMoney(21000))
    const rows = summaryRowsOf({ ...WIZARD, services: [1] })
    expect(rows[0]![1]).toBe("Maria Souza · (11) 91234-5678")
    expect(rows[2]![1]).toBe("Consulta")
    expect(rows[4]![1]).toBe("Natália Campos")
  })

  test("the services' step: one team only, and the steps not reached locked", () => {
    const { send, sent } = recorder<ScheduleNewEvents>()
    draw(() => <ScheduleNewScreen scope={WIZARD} send={send} draw={childViews().draw} />)
    const host = document.querySelector("[role=dialog]") as HTMLElement
    expect(host.textContent).toContain(t("schedule.new.oneTeam", { teams: `${t("schedule.team.veterinarian")}${t("schedule.team.and")}${t("schedule.team.groomer")}` }))
    const steps = host.querySelectorAll<HTMLButtonElement>(`.${ScheduleSel.wizardStep}`)
    expect(steps[3]!.disabled).toBe(true)
    expect(button(host, t("schedule.new.next")).disabled).toBe(true)
    click(host.querySelector(`.${ScheduleSel.serviceChoices} [role=checkbox], .${ScheduleSel.serviceChoices} input`))
    click(steps[1])
    expect(sent).toEqual([
      { event: "onToggleService", args: [1] },
      { event: "onStep", args: [2] },
    ])
  })

  test("the customer's step draws the picker; the times' step picks a time", () => {
    const children = childViews()
    draw(() => <ScheduleNewScreen scope={{ ...WIZARD, step: 1 }} send={recorder<ScheduleNewEvents>().send} draw={children.draw} />)
    expect(children.drawn.map((each) => each.vsid)).toEqual(["picker-1"])
  })

  test("the times' step and the confirmation", () => {
    const { send, sent } = recorder<ScheduleNewEvents>()
    draw(() => (
      <ScheduleNewScreen scope={{ ...WIZARD, step: 4, reachable: 5, mixedTeams: [], services: [1] }} send={send} draw={childViews().draw} />
    ))
    const host = document.querySelector("[role=dialog]") as HTMLElement
    click(button(host, "09:15"))
    type(field(host, t("schedule.new.from")), "1000")
    expect(sent).toEqual([
      { event: "onPickSlot", args: [14, "2027-01-11T09:15"] },
      { event: "fromTime", args: ["1000"] },
    ])
  })

  test("the confirmation books", () => {
    const { send, sent } = recorder<ScheduleNewEvents>()
    draw(() => (
      <ScheduleNewScreen scope={{ ...WIZARD, step: 5, reachable: 5, mixedTeams: [], services: [1] }} send={send} draw={childViews().draw} />
    ))
    const host = document.querySelector("[role=dialog]") as HTMLElement
    expect(host.querySelector(`.${ScheduleSel.summaryRows}`)?.textContent).toContain("Natália Campos")
    type(field(host, t("schedule.new.notes")), "Primeira vez")
    click(button(host, t("schedule.new.book")))
    expect(sent).toEqual([
      { event: "notes", args: ["Primeira vez"] },
      { event: "onConfirm", args: [] },
    ])
  })
})

const VISIT: ScheduleVisitState = {
  visit: 7,
  petId: 3,
  petName: "Rex",
  customerName: "Maria Souza",
  professionalName: "Natália Campos",
  serviceNames: ["Consulta"],
  start: "2027-01-11T09:00",
  end: "2027-01-11T09:30",
  status: "SCHEDULED",
  color: "#e0803a",
  price: 15000,
  notes: "",
  notesDraft: "",
  timeline: [{ status: "SCHEDULED", at: "2027-01-04T10:12", who: "Bruno Carvalho", note: "" }],
  steps: ["CONFIRMED", "IN_PROGRESS", "CANCELLED"],
  canEdit: true,
}

describe("the visit's dialog", () => {
  test("shows the visit, moves its status and saves its notes", () => {
    expect(whenLabelOf("2027-01-11T09:00", "2027-01-11T10:30")).toContain("09:00 – 10:30")
    const { scope, send, sent } = scoped<ScheduleVisitState, ScheduleVisitEvents>(VISIT)
    draw(() => <ScheduleVisitScreen scope={scope} send={send} />)
    const host = document.querySelector("[role=dialog]") as HTMLElement
    expect(host.querySelector(`.${ScheduleSel.timeline}`)?.textContent).toContain("Bruno Carvalho")
    expect(button(host, t("schedule.visit.saveNotes")).disabled).toBe(true)
    click(button(host, t("schedule.action.confirmed")))
    type(field(host, t("schedule.visit.notes")), "Trazer a carteira")
    click(button(host, t("schedule.visit.saveNotes")))
    click(button(host, t("schedule.visit.petRecord")))
    expect(sent).toEqual([
      { event: "onAdvance", args: ["CONFIRMED"] },
      { event: "notesDraft", args: ["Trazer a carteira"] },
      { event: "onSaveNotes", args: [] },
      { event: "onOpenPet", args: [] },
    ])
  })
})

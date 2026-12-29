import { afterEach, describe, expect, test } from "vitest"
import { type SettingsEvents, SettingsScreen } from "@root/views/restricted/settings/SettingsView"
import { type UnitSectionEvents, UnitSectionScreen } from "@root/views/restricted/settings/UnitSectionView"
import { type HoursSectionEvents, HoursSectionScreen } from "@root/views/restricted/settings/HoursSectionView"
import { type UsersSectionEvents, UsersSectionScreen } from "@root/views/restricted/settings/UsersSectionView"
import { type SettingsUserEvents, SettingsUserScreen } from "@root/views/restricted/settings/SettingsUserView"
import { APPEARANCE_KEY, applyAppearance, storedAppearance } from "@root/appearance"
import { t } from "@root/i18n"
import { button, click, draw, field, recorder, type } from "./support"
import GlobalSel from "@root/global-sel"
import SettingsSel from "@root/views/restricted/settings/settings-sel"
import { Density } from "@root/generated/contract/Density"
import { FontFamily } from "@root/generated/contract/FontFamily"
import { SettingsSection } from "@root/generated/contract/presenter/restricted/settings/SettingsSection"
import { Theme } from "@root/generated/contract/Theme"
import { Language } from "@root/generated/messages"

describe("the settings' screen", () => {
  test("lists the sections, draws those visited and hides the others", () => {
    const { send, sent } = recorder<SettingsEvents>()
    const host = draw(() => (
      <SettingsScreen
        scope={{ section: SettingsSection.HOURS, unitViewId: "u", hoursViewId: "h", unitName: "Centro" }}
        send={send}
        draw={(id) => <p data-view={id}>{id}</p>}
      />
    ))
    expect(host.querySelector("h2")?.textContent).toBe(t("settings.section.hours.label"))
    const sections = host.querySelectorAll<HTMLElement>(`.${SettingsSel.section}`)
    expect(sections).toHaveLength(2)
    expect(sections[0]!.hidden).toBe(true)
    expect(sections[1]!.hidden).toBe(false)
    click(button(host, t("settings.section.users.label")))
    click(button(host, t("settings.section.hours.label")))
    expect(sent).toEqual([{ event: "onSelectSection", args: [SettingsSection.USERS] }])
  })
})

describe("the settings' sections", () => {
  test("the store's details: what is typed, then the save", () => {
    const { send, sent } = recorder<UnitSectionEvents>()
    const host = draw(() => (
      <UnitSectionScreen scope={{ ready: true, name: "Centro", city: "São Paulo", state: "SP", goal: "1000.00" }} send={send} />
    ))
    type(field(host, t("settings.unit.name")), "Patas Centro")
    click(button(host, t("settings.save")))
    expect(sent).toEqual([
      { event: "name", args: ["Patas Centro"] },
      { event: "onSave", args: [] },
    ])
  })

  test("the hours: a day closed has its times off; the coming holidays are listed", () => {
    const { send, sent } = recorder<HoursSectionEvents>()
    const host = draw(() => (
      <HoursSectionScreen
        today="2026-12-28"
        scope={{
          ready: true,
          days: [
            { weekday: 0, open: false, start: "08:00", end: "18:00" },
            { weekday: 1, open: true, start: "08:00", end: "18:00" },
          ],
          holidays: ["2026-12-25", "2027-01-01"],
        }}
        send={send}
      />
    ))
    const sundayOpens = host.querySelector<HTMLInputElement>(`[aria-label="${t("settings.hours.opens", { day: t("settings.hours.weekdays.d0") })}"]`)!
    expect(sundayOpens.disabled).toBe(true)
    expect(host.querySelectorAll(`.${SettingsSel.holidayChips} .${GlobalSel.chip}`)).toHaveLength(1)
    click(host.querySelector(`.${GlobalSel.chipRemove}`))
    expect(sent).toEqual([{ event: "onToggleHoliday", args: ["2027-01-01"] }])
  })

  test("the users: a row opens one, and a new one", () => {
    const { send, sent } = recorder<UsersSectionEvents>()
    const host = draw(() => (
      <UsersSectionScreen
        scope={{ ready: true, rows: [{ id: 7, name: "Ana", login: "ana", profile: "MANAGER", units: ["Centro", "Norte"] }] }}
        send={send}
      />
    ))
    expect(host.textContent).toContain("Centro, Norte")
    expect(host.textContent).toContain(t("profiles.manager"))
    click(button(host, t("settings.users.add")))
    expect(sent).toEqual([{ event: "onNewUser", args: [] }])
  })
})

describe("a user's dialog", () => {
  test("a new one: the login typed, a store checked, the save", () => {
    const { send, sent } = recorder<SettingsUserEvents>()
    draw(() => (
      <SettingsUserScreen
        scope={{ profile: "RECEPTIONIST", units: [{ id: 1, name: "Centro", checked: true }, { id: 2, name: "Norte", checked: false }] }}
        send={send}
      />
    ))
    const dialog = document.querySelector("[role=dialog]") as HTMLElement
    expect(dialog.textContent).toContain(t("settings.user.titleNew"))
    expect(dialog.textContent).not.toContain(t("settings.user.remove"))
    type(field(dialog, t("settings.user.login")), "gil")
    type(field(dialog, t("settings.user.password")), "segredo1")
    click(button(dialog, t("settings.save")))
    expect(sent).toEqual([
      { event: "login", args: ["gil"] },
      { event: "onSave", args: ["segredo1"] },
    ])
  })

  test("oneself: neither the profile nor the deletion", () => {
    draw(() => (
      <SettingsUserScreen
        scope={{ userId: 1, isSelf: true, name: "Ana", login: "ana", profile: "MANAGER", units: [] }}
        send={recorder<SettingsUserEvents>().send}
      />
    ))
    const dialog = document.querySelector("[role=dialog]") as HTMLElement
    expect(dialog.textContent).toContain(t("settings.user.title", { name: "Ana" }))
    expect(dialog.textContent).not.toContain(t("settings.user.remove"))
  })
})

describe("the appearance, applied", () => {
  afterEach(() => {
    localStorage.clear()
    delete document.documentElement.dataset["theme"]
    delete document.documentElement.dataset["density"]
    document.documentElement.style.removeProperty("--font")
  })

  test("reads what the presentation kept, and paints the document", () => {
    localStorage.setItem(APPEARANCE_KEY, "theme=dark;density=compact;size=15;family=georgia;language=it-IT")
    expect(storedAppearance()).toEqual({ theme: Theme.DARK, density: Density.COMPACT, fontSize: 15, fontFamily: FontFamily.GEORGIA, language: Language.IT_IT })
    applyAppearance({ theme: Theme.DARK, density: Density.COMPACT, fontSize: 15, fontFamily: FontFamily.GEORGIA }, Language.EN_US, Language.EN_US)
    const root = document.documentElement
    expect(root.dataset["theme"]).toBe("dark")
    expect(root.dataset["density"]).toBe("compact")
    expect(root.style.getPropertyValue("--font-size")).toBe("15px")
    expect(root.style.getPropertyValue("--font")).toContain("Georgia")
  })
})

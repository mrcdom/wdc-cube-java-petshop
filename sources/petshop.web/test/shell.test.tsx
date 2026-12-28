import { createStore, flush } from "solid-js"
import { describe, expect, test } from "vitest"
import type { RestrictedState } from "@root/generated/contract/presenter/restricted/RestrictedScope"
import {
  type NavItemEvents,
  NavItemScreen,
  type RestrictedEvents,
  RestrictedScreen,
} from "@root/views/restricted/RestrictedView"
import { SectionScreen } from "@root/views/restricted/SectionView"
import { t } from "@root/i18n"
import { button, childViews, click, draw, recorder } from "./support"
import RestrictedSel from "@root/views/restricted/restricted-sel"

const ANA: RestrictedState = {
  userName: "Ana Ribeiro",
  userInitials: "AR",
  userHue: 200,
  profileLabel: { key: "profiles.manager" },
  units: [
    { id: 1, label: "São Paulo (SP)" },
    { id: 3, label: "Curitiba (PR)" },
  ],
  unitId: 3,
  menuViewIds: ["2f6e9d14c0ab:7", "2f6e9d14c0ab:8"],
  contentViewId: "5d27c8e1a6f3:9",
  menuExpanded: true,
}

describe("the store's shell", () => {
  test("says who is signed in, with their profile, and shows the unit worked in", () => {
    const { send } = recorder<RestrictedEvents>()
    const host = draw(() => <RestrictedScreen scope={ANA} send={send} draw={childViews().draw} />)
    expect(host.querySelector(`.${RestrictedSel.topbarUserLabel}`)?.textContent).toBe(`Ana Ribeiro · ${t("profiles.manager")}`)
    expect(host.querySelector(`.${RestrictedSel.avatar}`)?.textContent).toBe("AR")
    expect((host.querySelector(`.${RestrictedSel.avatar}`) as HTMLElement).style.background).toContain("200")
    expect(host.querySelector(`.${RestrictedSel.topbarUnit}`)?.textContent).toContain("Curitiba (PR)")
  })

  test("draws one item per section of the menu, and the section's screen in its body", () => {
    const { send } = recorder<RestrictedEvents>()
    const children = childViews()
    const host = draw(() => <RestrictedScreen scope={ANA} send={send} draw={children.draw} />)
    const menu = host.querySelector("nav")!
    expect([...menu.querySelectorAll("[data-vsid]")].map((item) => item.getAttribute("data-vsid"))).toEqual([
      "2f6e9d14c0ab:7",
      "2f6e9d14c0ab:8",
    ])
    expect(host.querySelector("main [data-vsid]")?.getAttribute("data-vsid")).toBe("5d27c8e1a6f3:9")
    expect(children.drawn.filter((child) => child.props).map((child) => child.props)).toEqual([
      { collapsed: false },
      { collapsed: false },
    ])
  })

  test("a collapsed menu tells its items, and the toggle says it would expand", () => {
    const [scope, setScope] = createStore<RestrictedState>({ ...ANA })
    const { send, sent } = recorder<RestrictedEvents>()
    const children = childViews()
    const host = draw(() => <RestrictedScreen scope={scope} send={send} draw={children.draw} />)
    const toggle = host.querySelector(`.${RestrictedSel.topbarMenu}`) as HTMLButtonElement
    expect(toggle.getAttribute("aria-label")).toBe(t("shell.collapseMenu"))
    click(toggle)
    expect(sent).toEqual([{ event: "onToggleMenu", args: [] }])

    setScope((s) => {
      s.menuExpanded = false
    })
    flush()
    expect(host.querySelector(`.${RestrictedSel.shell}`)?.classList.contains(RestrictedSel.shellCollapsed)).toBe(true)
    expect(toggle.getAttribute("aria-label")).toBe(t("shell.expandMenu"))
  })

  test("opens the tour and signs out", () => {
    const { send, sent } = recorder<RestrictedEvents>()
    const host = draw(() => <RestrictedScreen scope={ANA} send={send} draw={childViews().draw} />)
    click(button(host, t("shell.tour")))
    click(button(host, t("shell.signOut")))
    expect(sent.map((one) => one.event)).toEqual(["onOpenTour", "onSignOut"])
  })

  test("with a single unit, there is nothing to pick", () => {
    const { send } = recorder<RestrictedEvents>()
    const scope = { ...ANA, units: [{ id: 1, label: "São Paulo (SP)" }], unitId: 1 }
    const host = draw(() => <RestrictedScreen scope={scope} send={send} draw={childViews().draw} />)
    expect((host.querySelector(`.${RestrictedSel.topbarUnit} button`) as HTMLButtonElement).disabled).toBe(true)
  })
})

describe("an item of the menu", () => {
  test("shows its section, marks the one on show, and asks for it", () => {
    const { send, sent } = recorder<NavItemEvents>()
    const host = draw(() => (
      <NavItemScreen scope={{ icon: "pets", label: { key: "sections.pets" }, current: true }} send={send} />
    ))
    const link = host.querySelector("a")!
    expect(link.textContent).toBe(t("sections.pets"))
    expect(link.getAttribute("aria-current")).toBe("page")
    click(link)
    expect(sent).toEqual([{ event: "onSelect", args: [] }])
  })

  test("collapsed, keeps its name as the tip", () => {
    const { send } = recorder<NavItemEvents>()
    const host = draw(() => (
      <NavItemScreen scope={{ icon: "pets", label: { key: "sections.pets" } }} send={send} collapsed />
    ))
    const link = host.querySelector("a")!
    expect(link.getAttribute("title")).toBe(t("sections.pets"))
    expect(link.getAttribute("aria-current")).toBeNull()
  })
})

describe("a section not ported yet", () => {
  test("shows its name", () => {
    const host = draw(() => <SectionScreen scope={{ section: "stock", title: { key: "sections.stock" } }} />)
    expect(host.querySelector("h1")?.textContent).toBe(t("sections.stock"))
  })
})

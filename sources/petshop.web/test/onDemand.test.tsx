// The views that come on demand (ADR 0010): what shows while a module's script comes, when it came and when it did not;
// and that no module's view is back in the page's first script.
import { flush } from "solid-js"
import { afterEach, describe, expect, test, vi } from "vitest"
import type { ViewProps } from "@root/bridge"
import { t } from "@root/i18n"
import { onDemand, ScreenNotLoaded } from "@root/views/on-demand"
import { button, click, draw } from "./support"

const Pets = (props: ViewProps) => <p>the pets of {props.vsid}</p>

/** Lets a script's answer reach the view. */
async function settled(): Promise<void> {
  await new Promise((done) => setTimeout(done))
  flush()
}

afterEach(() => {
  vi.restoreAllMocks()
})

describe("a view on demand", () => {
  test("its module is fetched when it is first drawn, once", async () => {
    let come!: () => void
    const load = vi.fn(() => new Promise<{ Pets: typeof Pets }>((done) => (come = () => done({ Pets }))))
    const View = onDemand(load)("Pets")
    expect(load).not.toHaveBeenCalled()

    const page = draw(() => <View vsid="a:1" />)
    expect(page.querySelector("progress")?.getAttribute("aria-label")).toBe(t("connection.loadingScreen"))
    come()
    await settled()
    expect(page.textContent).toBe("the pets of a:1")
    expect(page.querySelector("progress")).toBeNull()

    const again = draw(() => <View vsid="a:2" />)
    expect(again.textContent, "drawn at once").toBe("the pets of a:2")
    expect(load).toHaveBeenCalledTimes(1)
  })

  test("a script that does not come says so, and offers a reload", async () => {
    const told = vi.spyOn(console, "error").mockImplementation(() => {})
    const View = onDemand(() => Promise.reject<{ Pets: typeof Pets }>(new TypeError("Failed to fetch")))("Pets")
    draw(() => <View vsid="a:1" />)
    await settled()
    expect(document.body.textContent).toContain(t("connection.screenNotLoaded"))
    expect(told).toHaveBeenCalledTimes(1)
  })

  test("the notice's button reloads the page", () => {
    const onReload = vi.fn()
    draw(() => <ScreenNotLoaded onReload={onReload} />)
    click(button(document, t("connection.reloadPage")))
    expect(onReload).toHaveBeenCalledTimes(1)
  })
})

describe("the page's first script", () => {
  const sources = import.meta.glob<string>("../src/**/*.{ts,tsx}", { query: "?raw", import: "default", eager: true })

  /** The sources `file` brings along: its imports and re-exports, but those of types and the ones on demand. */
  function broughtBy(file: string): string[] {
    const froms = [...sources[file]!.matchAll(/^(?:import|export)\s+(?!type\b)(?:[^"';]*?\sfrom\s+)?["']([^"']+)["']/gm)]
    return froms.flatMap(([, from]) => {
      const path = from!.startsWith("@root/")
        ? from!.replace("@root/", "../src/")
        : new URL(from!, `file:///${file.replace("../", "")}`).pathname.replace(/^\//, "../")
      return [`${path}.ts`, `${path}.tsx`, `${path}/index.ts`].filter((each) => each in sources)
    })
  }

  test("brings every module's registry, and none of their views nor their scopes' emitters", () => {
    const first = new Set(["../src/main.tsx"])
    for (const file of first) for (const brought of broughtBy(file)) first.add(brought)

    const modules = Object.keys(sources).filter((file) => file.endsWith("/views.ts"))
    expect(modules.length).toBeGreaterThan(0)
    for (const module of modules) {
      expect(first).toContain(module.replace("/views.ts", "/registry.ts"))
      for (const file of [module, ...broughtBy(module)]) {
        expect(first.has(file), `${file} comes with the page`).toBe(false)
      }
    }
    // the frame's own, and no other: a registry names its scopes by their ids (framework ADR 0171)
    const emitters = [...first].filter((file) => file.includes("/generated/contract/") && /^export class \w+Emitter/m.test(sources[file]!))
    expect(emitters.map((file) => file.split("/").pop()!).sort()).toEqual([
      "AlertScope.ts",
      "ConfirmScope.ts",
      "RestrictedScope.ts",
      "RootScope.ts",
      "SectionScope.ts",
    ])
  })
})

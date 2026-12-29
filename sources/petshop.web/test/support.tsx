// What the views' tests share: drawing a view into the document, the events a view sends, and child views. What a
// test drew is checked for accessibility when it ends (axe, WCAG 2.1 AA), as it was drawn for the state the test gave.
import { render } from "@solidjs/web"
import axe from "axe-core"
import { createStore, type Element, flush } from "solid-js"
import { afterEach, expect } from "vitest"
import type { Draw } from "@root/views/draw"
import { IsoDate } from "@root/generated/contract/iso"

let disposers: (() => void)[] = []

/**
 * The rules a view drawn on its own can be held to: the WCAG 2.1 AA ones, but those of a whole page (a view is no page:
 * its landmarks, title and language are the shell's) and the contrast (no colors are computed here: the design
 * tokens' test checks it, tokens.test.ts).
 */
const NOT_OF_A_VIEW = ["region", "landmark-one-main", "page-has-heading-one", "document-title", "html-has-lang", "bypass",
  "color-contrast"]

/** The violations of what is drawn, a line each. */
export async function violations(root: globalThis.Element = document.body): Promise<string[]> {
  const results = await axe.run(root, {
    runOnly: { type: "tag", values: ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"] },
    // a frame's content is the document it is given (a receipt), not the view's; none runs here
    iframes: false,
    rules: Object.fromEntries(NOT_OF_A_VIEW.map((rule) => [rule, { enabled: false }])),
  })
  return results.violations.flatMap((violation) =>
    violation.nodes.map((node) => `${violation.id}: ${node.target.join(" ")}: ${node.failureSummary?.replace(/\s+/g, " ")}`),
  )
}

afterEach(async () => {
  try {
    if (disposers.length && document.body.childElementCount) {
      expect(await violations(), "the accessibility of what the test drew").toEqual([])
    }
  } finally {
    for (const dispose of disposers) dispose()
    disposers = []
    document.body.replaceChildren()
  }
})

/** Draws `view` into a fresh element of the document; it is taken off after the test. */
export function draw(view: () => Element): HTMLElement {
  const host = document.createElement("div")
  document.body.append(host)
  disposers.push(render(view, host))
  flush()
  return host
}

/** One event a view sent: its name and its arguments. */
export type Sent = { event: string; args: unknown[] }

/**
 * A `send` that records every event a view sends, typed as the view's events (a Pick of the generated emitter): the
 * view calls `send.onSignIn("ana", "petshop")`, the test reads `sent` as `[{ event: "onSignIn", args: [...] }]`.
 */
export function recorder<E extends object>(): { send: E; sent: Sent[] } {
  const sent: Sent[] = []
  const send = new Proxy({} as E, {
    get: (_target, event) => (...args: unknown[]) => {
      sent.push({ event: String(event), args })
    },
  })
  return { send, sent }
}

/**
 * A scope's state in a store, and a recorder that writes back each field it is sent, as the bridge's field writer
 * does (framework ADR 0127): a writer that is no event (`send.street`, not `send.onSave`) keeps the value in the state,
 * so the view shows what was typed. The events (`onXxx`, framework ADR 0045) are only recorded.
 */
export function scoped<S extends object, E extends object>(initial: S): { scope: S; send: E; sent: Sent[] } {
  const [state, setScope] = createStore<Record<string, unknown>>(structuredClone(initial) as Record<string, unknown>)
  const sent: Sent[] = []
  const send = new Proxy({} as E, {
    get: (_target, name) => (...args: unknown[]) => {
      sent.push({ event: String(name), args })
      if (!String(name).startsWith("on")) {
        setScope((draft) => {
          draft[String(name)] = args[0]
        })
        flush()
      }
    },
  })
  return { scope: state as S, send, sent }
}

/** Child views drawn as markers (`<i data-vsid="...">`), recording the props each was given. */
export function childViews(): { draw: Draw; drawn: { vsid: string; props?: Record<string, unknown> }[] } {
  const drawn: { vsid: string; props?: Record<string, unknown> }[] = []
  const stand: Draw = (vsid, props) => {
    if (!vsid) return null
    drawn.push({ vsid, props })
    return (<i data-vsid={vsid} />) as Element
  }
  return { draw: stand, drawn }
}

/** Types into a text field as the user does: its value, then the input event. */
export function type(field: HTMLInputElement, value: string): void {
  field.value = value
  field.dispatchEvent(new Event("input", { bubbles: true }))
  flush()
}

/** Clicks an element and lets Solid draw what changed. */
export function click(element: Element | globalThis.Element | null | undefined): void {
  if (!(element instanceof HTMLElement)) throw new Error("nothing to click")
  element.click()
  flush()
}

/** The input labelled `label`. */
export function field(host: ParentNode, label: string): HTMLInputElement {
  const labelElement = [...host.querySelectorAll("label")].find((candidate) => candidate.textContent === label)
  const id = labelElement?.getAttribute("for")
  const input = id ? (host.querySelector(`#${CSS.escape(id)}`) as HTMLInputElement | null) : null
  if (!input) throw new Error(`no field labelled ${label}`)
  return input
}

/** The button whose text is `text`. */
export function button(host: ParentNode, text: string): HTMLButtonElement {
  const found = [...host.querySelectorAll("button")].find((candidate) => candidate.textContent?.trim() === text)
  if (!found) throw new Error(`no button "${text}" in: ${[...host.querySelectorAll("button")].map((b) => b.textContent).join(" | ")}`)
  return found
}

/** A day of a literal state, as the scopes carry it. */
export function day(text: string): IsoDate {
  const iso = IsoDate.of(text)
  if (!iso) throw new Error(`no day: ${text}`)
  return iso
}

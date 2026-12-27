// What the views' tests share: drawing a view into the document, the events a view sends, and child views.
import { render } from "@solidjs/web"
import { flush, type Element } from "solid-js"
import { afterEach } from "vitest"
import type { Draw } from "@root/views/draw"

let disposers: (() => void)[] = []

afterEach(() => {
  for (const dispose of disposers) dispose()
  disposers = []
  document.body.replaceChildren()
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

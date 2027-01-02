import { createStore, flush } from "solid-js"
import { describe, expect, test, vi } from "vitest"
import type { BrowserScope } from "@root/bridge"
import type { RootState } from "@root/generated/contract/presenter/RootScope"
import { type BrowserEvents, BrowserScreen, type Connection } from "@root/views/browser/BrowserView"
import { RootScreen, TOAST_MS } from "@root/views/root/RootView"
import { type AlertEvents, AlertScreen, type ConfirmEvents, ConfirmScreen } from "@root/views/dialog/DialogViews"
import { t } from "@root/i18n"
import { button, childViews, click, draw, recorder } from "./support"
import GlobalSel from "@root/global-sel"

function connection(stopped = false): Connection & { tries: number } {
  return {
    tries: 0,
    connect() {
      this.tries++
    },
    isStopped: () => stopped,
  }
}

describe("the page", () => {
  test("says it is opening until the first screen comes, then draws it", () => {
    const [scope, setScope] = createStore<BrowserScope>({})
    const { send } = recorder<BrowserEvents>()
    const children = childViews()
    const host = draw(() => <BrowserScreen scope={scope} send={send} connection={connection()} draw={children.draw} />)
    expect(host.textContent).toBe(t("connection.starting"))
    setScope((s) => {
      s.contentViewId = "7a1c90e4b2d3:1"
    })
    flush()
    expect(host.querySelector("[data-vsid]")?.getAttribute("data-vsid")).toBe("7a1c90e4b2d3:1")
  })

  test("while the connection is down, says when it tries again, and tries now when asked", () => {
    const { send } = recorder<BrowserEvents>()
    const link = connection()
    const scope: BrowserScope = { contentViewId: "7a1c90e4b2d3:1", error: { numAttempt: 2, delay: 3400 } as never }
    const host = draw(() => <BrowserScreen scope={scope} send={send} connection={link} draw={childViews().draw} />)
    const notice = host.querySelector("output")!
    expect(notice.textContent).toContain(t("connection.notConnected"))
    expect(notice.textContent).toContain(t("connection.reconnectingInSeconds", { seconds: "4" }))
    click(button(host, t("connection.retryNow")))
    expect(link.tries).toBe(1)
  })

  test("while the connection is down, the page is held under a shade: only the notice answers", async () => {
    const { send } = recorder<BrowserEvents>()
    const link = connection()
    const [scope, setScope] = createStore<BrowserScope>({ contentViewId: "7a1c90e4b2d3:1" })
    const host = draw(() => <BrowserScreen scope={scope} send={send} connection={link} draw={childViews().draw} />)
    const content = host.querySelector("[data-vsid]") as HTMLElement
    const shortcut = vi.fn()
    window.addEventListener("keydown", shortcut)
    const dialog = document.createElement("div")
    try {
      setScope((s) => {
        s.error = { numAttempt: 1, delay: 2000 } as never
      })
      flush()
      expect(host.querySelector(`.${GlobalSel.pageShade}`)).not.toBeNull()
      expect(content.closest("[inert]")).not.toBeNull()
      // what a portal mounts meanwhile is held too
      document.body.append(dialog)
      await Promise.resolve()
      expect(dialog.inert).toBe(true)
      // a key reaches no shortcut of the page
      document.body.dispatchEvent(new KeyboardEvent("keydown", { key: "F2", bubbles: true }))
      expect(shortcut).not.toHaveBeenCalled()
      // the notice still answers
      click(button(host, t("connection.retryNow")))
      expect(link.tries).toBe(1)
      // back: the page answers again
      setScope((s) => {
        delete s.error
      })
      flush()
      expect(host.querySelector(`.${GlobalSel.pageShade}`)).toBeNull()
      expect(content.closest("[inert]")).toBeNull()
      expect(dialog.inert).toBe(false)
      document.body.dispatchEvent(new KeyboardEvent("keydown", { key: "F2", bubbles: true }))
      expect(shortcut).toHaveBeenCalledTimes(1)
    } finally {
      window.removeEventListener("keydown", shortcut)
      dialog.remove()
    }
  })

  test("a wait of minutes is said in minutes; none left is now", () => {
    const { send } = recorder<BrowserEvents>()
    const [scope, setScope] = createStore<BrowserScope>({ error: { numAttempt: 60, delay: 120_000 } as never })
    const host = draw(() => <BrowserScreen scope={scope} send={send} connection={connection()} draw={childViews().draw} />)
    expect(host.textContent).toContain(t("connection.reconnectingInMinutes", { minutes: "2", seconds: "0" }))
    setScope((s) => {
      s.error = { numAttempt: 61, delay: 0 } as never
    })
    flush()
    expect(host.textContent).toContain(t("connection.reconnectingNow"))
  })

  test("the host's unexpected error, with its cause; its OK goes back", () => {
    const { send, sent } = recorder<BrowserEvents>()
    const scope: BrowserScope = { alertMessage: { id: -1, args: ["boom"] } }
    draw(() => <BrowserScreen scope={scope} send={send} connection={connection()} draw={childViews().draw} />)
    expect(document.querySelector(`.${GlobalSel.dialogBody} p`)?.textContent).toBe(t("error.unexpectedWithCause", { cause: "boom" }))
    click(button(document, t("components.ui.ok")))
    expect(sent).toEqual([{ event: "onAlertOk", args: [] }])
  })

  test("a page the bridge stopped shows the bridge's own text", () => {
    const { send } = recorder<BrowserEvents>()
    const scope: BrowserScope = { alertMessage: { id: -1, args: ["This page is out of date."] } }
    draw(() => <BrowserScreen scope={scope} send={send} connection={connection(true)} draw={childViews().draw} />)
    expect(document.querySelector(`.${GlobalSel.dialogBody} p`)?.textContent).toBe("This page is out of date.")
  })
})

describe("the page's body", () => {
  test("draws the content, the dialog place and the dialogs, each where its scope names it", () => {
    const children = childViews()
    const scope: RootState = { contentViewId: "e93a0b7c4d58:2", modalViewId: "a8c35f02e7d1:5", dialogViewId: undefined }
    draw(() => <RootScreen scope={scope} draw={children.draw} />)
    expect(children.drawn.map((child) => child.vsid)).toEqual(["e93a0b7c4d58:2", "a8c35f02e7d1:5"])
  })

  test("a notice waits while the pointer is on it, and its button closes it", () => {
    vi.useFakeTimers()
    try {
      const [scope, setScope] = createStore<RootState>({ errorSeq: 0 })
      const host = draw(() => <RootScreen scope={scope} draw={childViews().draw} />)
      setScope((s) => {
        s.errorMessage = { key: "apiError.api.internal" }
        s.errorSeq = 1
      })
      flush()
      const notice = host.querySelector("[role=alert]") as HTMLElement
      notice.dispatchEvent(new PointerEvent("pointermove", { bubbles: true }))
      flush()
      wait(TOAST_MS * 2)
      expect(host.querySelector("[role=alert]")).not.toBeNull()

      click(notice.querySelector(`[aria-label="${t("common.close")}"]`))
      wait(0)
      expect(host.querySelector("[role=alert]")).toBeNull()
    } finally {
      vi.useRealTimers()
    }
  })

  test("shows each new unexpected error once, the same text again included, and lets it go", () => {
    vi.useFakeTimers()
    try {
      const [scope, setScope] = createStore<RootState>({ errorSeq: 0 })
      const host = draw(() => <RootScreen scope={scope} draw={childViews().draw} />)
      expect(host.querySelector("[role=alert]")).toBeNull()

      setScope((s) => {
        s.errorMessage = { key: "apiError.api.internal" }
        s.errorSeq = 1
      })
      flush()
      expect(host.querySelector("[role=alert]")?.textContent).toBe(t("apiError.api.internal"))

      wait(TOAST_MS)
      expect(host.querySelector("[role=alert]")).toBeNull()

      setScope((s) => {
        s.errorSeq = 2
      })
      flush()
      expect(host.querySelector("[role=alert]")?.textContent).toBe(t("apiError.api.internal"))
    } finally {
      vi.useRealTimers()
    }
  })
})

/** Lets `ms` pass, and what it set off: a notice leaves on a timer of its own once it closes. */
function wait(ms: number): void {
  vi.advanceTimersByTime(ms)
  flush()
  vi.advanceTimersByTime(0)
  flush()
}

describe("the application's dialogs", () => {
  test("a confirmation says yes or no", () => {
    const { send, sent } = recorder<ConfirmEvents>()
    draw(() => <ConfirmScreen scope={{ message: { key: "shell.unitChanged", args: { unit: "Campinas" } } }} send={send} />)
    expect(document.body.textContent).toContain(t("shell.unitChanged", { unit: "Campinas" }))
    // its answers are yes and no: "Cancel" would be read as the answer to "Cancel the sale?"
    click(button(document, t("components.ui.yes")))
    click(button(document, t("components.ui.no")))
    expect(sent.map((one) => one.event)).toEqual(["onYes", "onNo"])
  })

  test("an alert takes its title and its tone from the scope", () => {
    const { send, sent } = recorder<AlertEvents>()
    draw(() => (
      <AlertScreen
        scope={{ severity: "WARNING", title: { key: "shell.unitChangedTitle" }, message: { key: "root.sessionLost" } }}
        send={send}
      />
    ))
    expect(document.querySelector("[role=alertdialog]")?.textContent).toContain(t("shell.unitChangedTitle"))
    expect(document.querySelector(`.${GlobalSel.dialogBody} p`)?.classList.contains(GlobalSel.textWarn)).toBe(true)
    click(button(document, t("components.ui.ok")))
    expect(sent).toEqual([{ event: "onClose", args: [] }])
  })
})

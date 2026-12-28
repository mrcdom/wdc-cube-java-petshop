// The page: the root of every screen (the bridge's browser view), the request on its way, the connection, the alert.
import { Show, onCleanup, onSettled, type Element } from "solid-js"
import bridge, { BrowserEmitter, type BrowserScope, type ViewProps } from "@root/bridge"
import { t } from "@root/i18n"
import { Button, DialogFrame } from "@root/components/ui"
import { type Draw, drawView } from "../draw"
import { holdPage } from "./hold"
import Sel from "@root/global-sel"

/** The host's alert of an unexpected error: its argument, when present, is the cause's message. */
const ALERT_UNEXPECTED_ERROR = -1

export type BrowserEvents = Pick<BrowserEmitter, "onAlertOk">

/** What the page asks of the bridge itself: try to connect now, and whether the alert is the bridge's own. */
export type Connection = { connect(): void; isStopped(): boolean }

export function BrowserScreen(props: { scope: BrowserScope; send: BrowserEvents; connection: Connection; draw: Draw }): Element {
  const alertText = () => {
    const alert = props.scope.alertMessage
    if (!alert) return ""
    const cause = alert.args?.[0]
    if (alert.id === ALERT_UNEXPECTED_ERROR && !props.connection.isStopped()) {
      return cause ? t("error.unexpectedWithCause", { cause }) : t("error.unexpected")
    }
    return cause || t("error.unexpected")
  }
  return (
    <div class={Sel.page}>
      <Show when={props.scope.submitting}>
        <div class={Sel.pageBusy} role="progressbar" aria-label={t("connection.reconnectingNow")} />
      </Show>
      <Show when={props.scope.error}>
        {(error) => <ConnectionNotice delay={error().delay} connection={props.connection} />}
      </Show>
      <Show when={props.scope.contentViewId} fallback={<div class={Sel.pageStarting}>{t("connection.starting")}</div>}>
        {(vsid) => props.draw(vsid())}
      </Show>
      <Show when={props.scope.alertMessage}>
        <DialogFrame
          title={t("common.notice")}
          size="sm"
          role="alertdialog"
          onClose={() => props.send.onAlertOk()}
          footer={
            <Button variant="primary" onClick={() => props.send.onAlertOk()}>
              {t("components.ui.ok")}
            </Button>
          }
        >
          <p class={Sel.textDanger}>{alertText()}</p>
        </DialogFrame>
      </Show>
    </div>
  )
}

/**
 * The connection dropped: the page is held under a shade, and only this notice answers: when the bridge tries again
 * (`delay`, the milliseconds left), and a way to try now.
 */
function ConnectionNotice(props: { delay: number; connection: Connection }): Element {
  let notice!: HTMLDivElement
  onSettled(() => holdPage(notice))
  const left = () => Math.max(0, Math.ceil(props.delay / 1000))
  const when = () => {
    const seconds = left()
    if (seconds <= 0) return t("connection.reconnectingNow")
    return seconds >= 60
      ? t("connection.reconnectingInMinutes", { minutes: String(Math.floor(seconds / 60)), seconds: String(seconds % 60) })
      : t("connection.reconnectingInSeconds", { seconds: String(seconds) })
  }
  return (
    <div class={Sel.pageConnection} ref={notice}>
      <div class={Sel.pageShade} aria-hidden="true" />
      <div class={Sel.pageConnectionNotice} role="status">
        <b>{t("connection.notConnected")}</b>
        <span>{when()}</span>
        <Show when={left() > 0}>
          <button type="button" class={Sel.linkBtn} onClick={() => props.connection.connect()}>
            {t("connection.retryNow")}
          </button>
        </Show>
      </div>
    </div>
  )
}

/** The binding: the page starts the bridge when it is on screen, and stops it when it leaves. */
export function BrowserView(props: ViewProps): Element {
  const { scope, send } = bridge.bindView(props, BrowserEmitter)
  onSettled(() => bridge.onStart())
  onCleanup(() => bridge.onStop())
  return <BrowserScreen scope={scope} send={send} connection={bridge} draw={drawView} />
}

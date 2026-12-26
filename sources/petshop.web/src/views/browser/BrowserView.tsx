// The page: the root of every screen (the bridge's browser view), the request on its way, the connection, the alert.
import { Show, createSignal, onCleanup, onSettled, type Element } from "solid-js"
import bridge, { BrowserEmitter, type ViewProps } from "@root/bridge"
import { t } from "@root/i18n"
import { Button, DialogFrame } from "@root/components/ui"

/** The host's alert of an unexpected error: its argument, when present, is the cause's message. */
const ALERT_UNEXPECTED_ERROR = -1

export function BrowserView(props: ViewProps): Element {
  const { scope, send } = bridge.bindView(props, BrowserEmitter)
  onSettled(() => bridge.onStart())
  onCleanup(() => bridge.onStop())

  const alertText = () => {
    const alert = scope.alertMessage
    if (!alert) return ""
    const cause = alert.args?.[0]
    if (alert.id === ALERT_UNEXPECTED_ERROR && !bridge.isStopped()) {
      return cause ? t("error.unexpectedWithCause", { cause }) : t("error.unexpected")
    }
    return cause || t("error.unexpected")
  }

  return (
    <div class="page">
      <Show when={scope.submitting}>
        <div class="page-busy" role="progressbar" aria-label={t("connection.reconnectingNow")} />
      </Show>
      <Show when={scope.error}>{(error) => <ConnectionNotice delay={error().delay} />}</Show>
      <Show when={scope.contentViewId} fallback={<div class="page-starting">{t("connection.starting")}</div>}>
        {(vsid) => bridge.createView(vsid())}
      </Show>
      <Show when={scope.alertMessage}>
        <DialogFrame
          title={t("common.notice")}
          size="sm"
          role="alertdialog"
          onClose={() => send.onAlertOk()}
          footer={
            <Button variant="primary" onClick={() => send.onAlertOk()}>
              {t("components.ui.ok")}
            </Button>
          }
        >
          <p class="alert-message tone-danger">{alertText()}</p>
        </DialogFrame>
      </Show>
    </div>
  )
}

/** The connection dropped: when the bridge tries again, and a way to try now. */
function ConnectionNotice(props: { delay: number }): Element {
  const [now, setNow] = createSignal(Date.now())
  const start = Date.now()
  const timer = setInterval(() => setNow(Date.now()), 1000)
  onCleanup(() => clearInterval(timer))
  const left = () => Math.max(0, Math.ceil((props.delay - (now() - start)) / 1000))
  const when = () => {
    const seconds = left()
    if (seconds <= 0) return t("connection.reconnectingNow")
    return seconds >= 60
      ? t("connection.reconnectingInMinutes", { minutes: String(Math.floor(seconds / 60)), seconds: String(seconds % 60) })
      : t("connection.reconnectingInSeconds", { seconds: String(seconds) })
  }
  return (
    <div class="page-connection" role="status">
      <div>
        <b>{t("connection.notConnected")}</b>
        <span>{when()}</span>
        <Show when={left() > 0}>
          <button type="button" class="link-btn" onClick={() => bridge.connect()}>
            {t("connection.retryNow")}
          </button>
        </Show>
      </div>
    </div>
  )
}

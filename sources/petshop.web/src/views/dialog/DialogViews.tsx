// The framework's confirmation and alert (framework Dialogs), drawn over the screen.
import { type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { AlertEmitter } from "@root/generated/contract/br/com/wdc/framework/cube/AlertScope"
import { ConfirmEmitter } from "@root/generated/contract/br/com/wdc/framework/cube/ConfirmScope"
import { Button, DialogFrame } from "@root/components/ui"
import { t, tm } from "@root/i18n"

export function ConfirmView(props: ViewProps): Element {
  const { scope, send } = bridge.bindView(props, ConfirmEmitter)
  return (
    <DialogFrame
      title={tm(scope.title) || t("common.notice")}
      size="sm"
      role="alertdialog"
      onClose={() => send.onNo()}
      footer={
        <>
          <Button onClick={() => send.onNo()}>{t("common.cancel")}</Button>
          <Button variant="primary" onClick={() => send.onYes()}>
            {t("components.ui.ok")}
          </Button>
        </>
      }
    >
      <p>{tm(scope.message)}</p>
    </DialogFrame>
  )
}

export function AlertView(props: ViewProps): Element {
  const { scope, send } = bridge.bindView(props, AlertEmitter)
  const tone = () => {
    const severity = (scope.severity ?? "").toLowerCase()
    return severity === "error" ? "danger" : severity === "warning" ? "warn" : severity === "success" ? "ok" : "info"
  }
  return (
    <DialogFrame
      title={tm(scope.title) || t("common.notice")}
      size="sm"
      role="alertdialog"
      onClose={() => send.onClose()}
      footer={
        <Button variant="primary" onClick={() => send.onClose()}>
          {t("components.ui.ok")}
        </Button>
      }
    >
      <p class={["alert-message", `tone-${tone()}`]}>{tm(scope.message)}</p>
    </DialogFrame>
  )
}

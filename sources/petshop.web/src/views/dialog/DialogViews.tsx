// The framework's confirmation and alert (framework Dialogs), drawn over the screen.
import { type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { AlertEmitter, type AlertState } from "@root/generated/contract/br/com/wdc/framework/cube/AlertScope"
import { ConfirmEmitter, type ConfirmState } from "@root/generated/contract/br/com/wdc/framework/cube/ConfirmScope"
import { Button, DialogFrame } from "@root/components/ui"
import { t, tm } from "@root/i18n"
import Sel from "@root/global-sel"
import { AlertSeverity } from "@root/generated/contract/br/com/wdc/framework/cube/AlertSeverity"

export type ConfirmEvents = Pick<ConfirmEmitter, "onYes" | "onNo">
export type AlertEvents = Pick<AlertEmitter, "onClose">

export function ConfirmScreen(props: { scope: ConfirmState; send: ConfirmEvents }): Element {
  return (
    <DialogFrame
      title={tm(props.scope.title) || t("common.notice")}
      size="sm"
      role="alertdialog"
      onClose={() => props.send.onNo()}
      footer={
        <>
          <Button onClick={() => props.send.onNo()}>{t("components.ui.no")}</Button>
          <Button variant="primary" onClick={() => props.send.onYes()}>
            {t("components.ui.yes")}
          </Button>
        </>
      }
    >
      <p>{tm(props.scope.message)}</p>
    </DialogFrame>
  )
}

/** The tone of an alert, by its severity. */
export function toneOf(severity: AlertSeverity | undefined): "danger" | "warn" | "ok" | "info" {
  switch (severity) {
    case AlertSeverity.ERROR:
      return "danger"
    case AlertSeverity.WARNING:
      return "warn"
    case AlertSeverity.SUCCESS:
      return "ok"
    default:
      return "info"
  }
}

const TONES = { danger: Sel.textDanger, warn: Sel.textWarn, ok: Sel.textOk, info: Sel.textInfo } as const

export function AlertScreen(props: { scope: AlertState; send: AlertEvents }): Element {
  return (
    <DialogFrame
      title={tm(props.scope.title) || t("common.notice")}
      size="sm"
      role="alertdialog"
      onClose={() => props.send.onClose()}
      footer={
        <Button variant="primary" onClick={() => props.send.onClose()}>
          {t("components.ui.ok")}
        </Button>
      }
    >
      <p class={TONES[toneOf(props.scope.severity)]}>{tm(props.scope.message)}</p>
    </DialogFrame>
  )
}

export function ConfirmView(props: ViewProps): Element {
  return <ConfirmScreen {...bridge.bindView(props, ConfirmEmitter)} />
}

export function AlertView(props: ViewProps): Element {
  return <AlertScreen {...bridge.bindView(props, AlertEmitter)} />
}

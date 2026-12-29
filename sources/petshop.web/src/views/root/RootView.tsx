// The page's body: the door or the store's shell; a dialog place over it (the tour); the confirmations and alerts
// over everything; and each unexpected error, as a passing notice (Kobalte's toast: its timer pauses while the pointer
// or the focus is on it, Escape or its button closes it, and its region is a landmark the hotkey reaches).
import { Toast, toaster } from "@kobalte/core/toast"
import { createEffect, onCleanup, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { RootEmitter, type RootState } from "@root/generated/contract/presenter/RootScope"
import { applyAppearance } from "@root/appearance"
import { BROWSER_LANGUAGE, LANGUAGE, t, tm } from "@root/i18n"
import { Icon } from "@root/components/ui"
import { languageOf } from "@root/generated/messages"
import { type Draw, drawView } from "../draw"
import Sel from "@root/global-sel"

/** How long a notice of an unexpected error stays. */
export const TOAST_MS = 6000

export function RootScreen(props: { scope: RootState; draw: Draw }): Element {
  const s = props.scope
  let shown = s.errorSeq ?? 0
  // each new count is a new error, even with the same text: shown once
  createEffect(
    () => s.errorSeq ?? 0,
    (seq) => {
      if (seq === shown) return
      shown = seq
      const text = tm(s.errorMessage)
      toaster.show((toast) => (
        // an error the user did not ask for: read at once (role alert)
        <Toast as="div" toastId={toast.toastId} class={Sel.toast} role="alert">
          <Toast.Description class={Sel.toastText}>{text}</Toast.Description>
          <Toast.CloseButton class={[Sel.iconBtn, Sel.toastClose]} aria-label={t("common.close")}>
            <Icon name="close" size={14} />
          </Toast.CloseButton>
        </Toast>
      ))
    },
  )
  // the toaster is the page's: its notices go with the body that showed them (after the disposal, which writes nothing)
  onCleanup(() => queueMicrotask(() => toaster.clear()))
  // the reader's appearance: the page applies it; a new language reloads it
  createEffect(
    () => s.appearance,
    (appearance) => {
      if (appearance) {
        applyAppearance(appearance, appearance.language ? languageOf(appearance.language) : BROWSER_LANGUAGE, LANGUAGE)
      }
    },
  )
  return (
    <div class={Sel.root}>
      {props.draw(s.contentViewId)}
      {props.draw(s.modalViewId)}
      {props.draw(s.dialogViewId)}
      <Toast.Region class={Sel.toastRegion} duration={TOAST_MS} limit={3} aria-label={t("root.notifications", { hotkey: "Alt+T" })}>
        {/* divs, not Kobalte's list: an alert is no list item */}
        <Toast.List as="div" class={Sel.toastList} />
      </Toast.Region>
    </div>
  )
}

export function RootView(props: ViewProps): Element {
  const { scope } = bridge.bindView(props, RootEmitter)
  return <RootScreen scope={scope} draw={drawView} />
}

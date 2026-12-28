// The page's body: the door or the store's shell; a dialog place over it (the tour); the confirmations and alerts
// over everything; and the last unexpected error, as a passing notice.
import { Show, createEffect, createSignal, onCleanup, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { RootEmitter, type RootState } from "@root/generated/contract/presenter/RootScope"
import { applyAppearance } from "@root/appearance"
import { BROWSER_LANGUAGE, LANGUAGE, tm } from "@root/i18n"
import { languageOf } from "@root/generated/messages"
import { type Draw, drawView } from "../draw"
import Sel from "@root/global-sel"

/** How long a notice of an unexpected error stays. */
export const TOAST_MS = 6000

export function RootScreen(props: { scope: RootState; draw: Draw }): Element {
  const s = props.scope
  const [toast, setToast] = createSignal<string>()
  let shown = s.errorSeq ?? 0
  let timer: ReturnType<typeof setTimeout> | undefined
  // each new count is a new error, even with the same text: shown once
  createEffect(
    () => s.errorSeq ?? 0,
    (seq) => {
      if (seq === shown) return
      shown = seq
      setToast(tm(s.errorMessage))
      clearTimeout(timer)
      timer = setTimeout(() => setToast(undefined), TOAST_MS)
    },
  )
  onCleanup(() => clearTimeout(timer))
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
      <Show when={toast()}>
        <div class={Sel.toast} role="alert">
          {toast()}
        </div>
      </Show>
    </div>
  )
}

export function RootView(props: ViewProps): Element {
  const { scope } = bridge.bindView(props, RootEmitter)
  return <RootScreen scope={scope} draw={drawView} />
}

// The page's body: the door or the store's shell; a dialog place over it (the tour); the confirmations and alerts
// over everything; and the last unexpected error, as a passing notice.
import { Show, createEffect, createSignal, onCleanup, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { RootEmitter } from "@root/generated/contract/presenter/RootScope"
import { tm } from "@root/i18n"

/** How long a notice of an unexpected error stays. */
const TOAST_MS = 6000

export function RootView(props: ViewProps): Element {
  const { scope } = bridge.bindView(props, RootEmitter)
  const [toast, setToast] = createSignal<string>()
  let shown = scope.errorSeq ?? 0
  let timer: ReturnType<typeof setTimeout> | undefined
  // each new count is a new error, even with the same text: shown once
  createEffect(
    () => scope.errorSeq ?? 0,
    (seq) => {
      if (seq === shown) return
      shown = seq
      setToast(tm(scope.errorMessage))
      clearTimeout(timer)
      timer = setTimeout(() => setToast(undefined), TOAST_MS)
    },
  )
  onCleanup(() => clearTimeout(timer))
  return (
    <div class="root">
      {bridge.createView(scope.contentViewId)}
      {bridge.createView(scope.modalViewId)}
      {bridge.createView(scope.dialogViewId)}
      <Show when={toast()}>
        <div class="toast" role="alert">
          {toast()}
        </div>
      </Show>
    </div>
  )
}

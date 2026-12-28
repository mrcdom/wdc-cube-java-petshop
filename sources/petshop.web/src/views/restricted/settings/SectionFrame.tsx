// What every section shows around its body: the load's failure, how the last save went, the wait for the first load.
import { Show, type Element } from "solid-js"
import type { ScopeError } from "@root/generated/contract/br/com/wdc/framework/cube/ScopeError"
import type { Message } from "@root/generated/contract/br/com/wdc/petshop/i18n/Message"
import { Button } from "@root/components/ui"
import { t, tm } from "@root/i18n"
import Sel from "./settings-sel"

export type SectionState = {
  loading?: boolean
  ready?: boolean
  error?: ScopeError
  message?: Message
  messageIsError?: boolean
}

export function SectionFrame(props: { scope: SectionState; onRetry: () => void; children?: Element }): Element {
  const s = props.scope
  return (
    <div class={[Sel.flexCol, Sel.gap12]}>
      <Show when={s.error?.message}>
        <p class={Sel.formError} role="alert">
          {tm(s.error?.message)}{" "}
          <Button size="sm" onClick={() => props.onRetry()}>
            {t("components.ui.retry")}
          </Button>
        </p>
      </Show>
      <Show when={s.message}>
        <p class={s.messageIsError ? Sel.formError : Sel.notice} role={s.messageIsError ? "alert" : "status"}>
          {tm(s.message)}
        </p>
      </Show>
      <Show when={s.ready} fallback={<p class={Sel.textSecondary}>{s.loading ? t("components.ui.loading") : ""}</p>}>
        {props.children}
      </Show>
    </div>
  )
}

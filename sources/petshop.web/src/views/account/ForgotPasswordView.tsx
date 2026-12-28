// The recovery of a password.
import { Show, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  ForgotPasswordEmitter,
  type ForgotPasswordState,
} from "@root/generated/contract/presenter/account/forgot/ForgotPasswordScope"
import { Button, TextField } from "@root/components/ui"
import { t, tm } from "@root/i18n"
import { Door } from "./Door"
import Sel from "./account-sel"

export type ForgotPasswordEvents = Pick<ForgotPasswordEmitter, "onSend" | "onBack">

export function ForgotPasswordScreen(props: { scope: ForgotPasswordState; send: ForgotPasswordEvents }): Element {
  const s = props.scope
  const [login, setLogin] = createSignal(s.login ?? "")
  const canSend = () => !s.busy && login().trim() !== ""
  return (
    <Door subtitle={t("account.forgotSubtitle")}>
      <form
        class={[Sel.flexCol, Sel.gap12]}
        onSubmit={(event) => {
          event.preventDefault()
          if (canSend()) props.send.onSend(login())
        }}
      >
        <TextField label={t("account.user")} value={login()} onInput={setLogin} autocomplete="username" autofocus />
        <Show when={s.sent}>
          {(sent) => (
            <p class={Sel.doorMessage} role="status">
              {tm(sent())}
            </p>
          )}
        </Show>
        <Show when={s.error}>
          {(error) => (
            <p class={Sel.doorError} role="alert">
              {tm(error().message)}
            </p>
          )}
        </Show>
        <Button type="submit" variant="primary" disabled={!canSend()}>
          {s.busy ? t("account.sending") : t("account.send")}
        </Button>
        <button type="button" class={Sel.linkBtn} onClick={() => props.send.onBack()}>
          {t("account.back")}
        </button>
      </form>
    </Door>
  )
}

export function ForgotPasswordView(props: ViewProps): Element {
  return <ForgotPasswordScreen {...bridge.bindView(props, ForgotPasswordEmitter)} />
}

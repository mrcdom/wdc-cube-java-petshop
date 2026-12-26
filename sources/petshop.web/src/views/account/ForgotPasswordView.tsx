// The recovery of a password.
import { Show, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { ForgotPasswordEmitter } from "@root/generated/contract/presenter/account/forgot/ForgotPasswordScope"
import { Button, TextField } from "@root/components/ui"
import { t, tm } from "@root/i18n"
import { Door } from "./Door"

export function ForgotPasswordView(props: ViewProps): Element {
  const { scope, send } = bridge.bindView(props, ForgotPasswordEmitter)
  const [login, setLogin] = createSignal(scope.login ?? "")
  const canSend = () => !scope.busy && login().trim() !== ""
  return (
    <Door subtitle={t("account.forgotSubtitle")}>
      <form
        class="stack"
        onSubmit={(event) => {
          event.preventDefault()
          if (canSend()) send.onSend(login())
        }}
      >
        <TextField label={t("account.user")} value={login()} onInput={setLogin} autocomplete="username" autofocus />
        <Show when={scope.sent}>
          {(sent) => (
            <p class="door-message" role="status">
              {tm(sent())}
            </p>
          )}
        </Show>
        <Show when={scope.error}>
          {(error) => (
            <p class="door-error" role="alert">
              {tm(error().message)}
            </p>
          )}
        </Show>
        <Button type="submit" variant="primary" disabled={!canSend()}>
          {scope.busy ? t("account.sending") : t("account.send")}
        </Button>
        <button type="button" class="link-btn" onClick={() => send.onBack()}>
          {t("account.back")}
        </button>
      </form>
    </Door>
  )
}

// The sign-in. The fields are the view's until a try: the login and the password go together, the password ciphered.
import { Show, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { SignInEmitter } from "@root/generated/contract/presenter/account/signin/SignInScope"
import { Button, TextField } from "@root/components/ui"
import { t, tm, type MessageKey } from "@root/i18n"
import { Door } from "./Door"

export function SignInView(props: ViewProps): Element {
  const { scope, send } = bridge.bindView(props, SignInEmitter)
  const [login, setLogin] = createSignal(scope.login ?? "")
  const [password, setPassword] = createSignal("")
  const canSubmit = () => !scope.busy && login().trim() !== "" && password() !== ""
  const submit = () => {
    if (canSubmit()) send.onSignIn(login(), password())
  }
  // the password and one user of each profile, the profile in the reader's language
  const hint = () =>
    t("account.demoHint", {
      password: scope.demoPassword ?? "",
      users: (scope.demoUsers ?? [])
        .map((user) => `${user.login} (${t(`profiles.${(user.profile ?? "").toLowerCase()}` as MessageKey).toLowerCase()})`)
        .join(", "),
    })
  return (
    <Door subtitle={t("account.signInSubtitle")}>
      <form
        class="stack"
        onSubmit={(event) => {
          event.preventDefault()
          submit()
        }}
      >
        <TextField label={t("account.user")} value={login()} onInput={setLogin} autocomplete="username" autofocus />
        <TextField
          label={t("account.password")}
          type="password"
          value={password()}
          onInput={setPassword}
          autocomplete="current-password"
        />
        <Show when={scope.error}>
          {(error) => (
            <p class="door-error" role="alert">
              {tm(error().message)}
            </p>
          )}
        </Show>
        <Button type="submit" variant="primary" disabled={!canSubmit()}>
          {scope.busy ? t("account.signingIn") : t("account.signIn")}
        </Button>
        <button type="button" class="link-btn" onClick={() => send.onForgot(login())}>
          {t("account.forgot")}
        </button>
      </form>
      {/* the catalog's text, with the password in bold */}
      <p class="door-hint" innerHTML={hint()} />
    </Door>
  )
}

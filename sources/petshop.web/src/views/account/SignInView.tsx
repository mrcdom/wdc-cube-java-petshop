// The sign-in. The fields are the view's until a try: the login and the password go together, the password ciphered.
import { For, Show, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { SignInEmitter, type SignInState } from "@root/generated/contract/presenter/account/signin/SignInScope"
import type { DemoUser } from "@root/generated/contract/presenter/account/signin/DemoUser"
import { Button, TextField } from "@root/components/ui"
import { t, tm, tMarked, type MessageKey, type TextSegment } from "@root/i18n"
import { Door } from "./Door"
import Sel from "./account-sel"

export type SignInEvents = Pick<SignInEmitter, "onSignIn" | "onForgot">

/**
 * The demonstration's hint: the password, in bold, and one user of each profile, the profile in the reader's
 * language; in the catalog's pieces, the logins always as text.
 */
export function demoHint(password: string | undefined, users: DemoUser[] | undefined): TextSegment[] {
  return tMarked("account.demoHint", {
    password: password ?? "",
    users: (users ?? [])
      .map((user) => {
        const profile = t(`profiles.${(user.profile ?? "").toLowerCase()}` as MessageKey)
        return `${user.login} (${profile.toLowerCase()})`
      })
      .join(", "),
  })
}

export function SignInScreen(props: { scope: SignInState; send: SignInEvents }): Element {
  const s = props.scope
  const [login, setLogin] = createSignal(s.login ?? "")
  const [password, setPassword] = createSignal("")
  const canSubmit = () => !s.busy && login().trim() !== "" && password() !== ""
  const submit = () => {
    if (canSubmit()) props.send.onSignIn(login(), password())
  }
  return (
    <Door subtitle={t("account.signInSubtitle")}>
      <form
        class={[Sel.flexCol, Sel.gap12]}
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
        <Show when={s.error}>
          {(error) => (
            <p class={Sel.doorError} role="alert">
              {tm(error().message)}
            </p>
          )}
        </Show>
        <Button type="submit" variant="primary" disabled={!canSubmit()}>
          {s.busy ? t("account.signingIn") : t("account.signIn")}
        </Button>
        <button type="button" class={Sel.linkBtn} onClick={() => props.send.onForgot(login())}>
          {t("account.forgot")}
        </button>
      </form>
      <p class={Sel.doorHint}>
        <For each={demoHint(s.demoPassword, s.demoUsers)}>
          {(segment) => (segment.bold ? <b>{segment.text}</b> : segment.text)}
        </For>
      </p>
    </Door>
  )
}

export function SignInView(props: ViewProps): Element {
  return <SignInScreen {...bridge.bindView(props, SignInEmitter)} />
}

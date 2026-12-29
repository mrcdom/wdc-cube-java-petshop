import { createStore } from "solid-js"
import { flush } from "solid-js"
import { describe, expect, test } from "vitest"
import type { SignInState } from "@root/generated/contract/presenter/account/signin/SignInScope"
import { type SignInEvents, SignInScreen } from "@root/views/account/SignInView"
import { t } from "@root/i18n"
import { button, click, draw, field, recorder, type } from "./support"
import AccountSel from "@root/views/account/account-sel"

const DEMO: SignInState = {
  login: "",
  busy: false,
  demoPassword: "petshop",
  demoUsers: [
    { login: "ana", profile: "MANAGER" },
    { login: "elisa", profile: "CASHIER" },
  ],
}

describe("the sign-in", () => {
  test("sends the login and the password, only once both are there", () => {
    const { send, sent } = recorder<SignInEvents>()
    const host = draw(() => <SignInScreen scope={DEMO} send={send} />)
    const signIn = button(host, t("account.signIn"))
    expect(signIn.disabled).toBe(true)

    type(field(host, t("account.user")), " ana ")
    expect(signIn.disabled).toBe(true)
    type(field(host, t("account.password")), "petshop")
    expect(signIn.disabled).toBe(false)

    click(signIn)
    expect(sent).toEqual([{ event: "onSignIn", args: [" ana ", "petshop"] }])
  })

  test("starts with the login of the last try", () => {
    const { send } = recorder<SignInEvents>()
    const host = draw(() => <SignInScreen scope={{ ...DEMO, login: "bruno" }} send={send} />)
    expect(field(host, t("account.user")).value).toBe("bruno")
  })

  test("shows why the last try failed, in the reader's language", () => {
    const { send } = recorder<SignInEvents>()
    const scope: SignInState = { ...DEMO, error: { code: 1, message: { key: "error.signin.unrecognized" } } }
    const host = draw(() => <SignInScreen scope={scope} send={send} />)
    expect(host.querySelector("[role=alert]")?.textContent).toBe(t("error.signin.unrecognized"))
  })

  test("while a try is on its way, says so and sends nothing", () => {
    const [scope, setScope] = createStore<SignInState>({ ...DEMO })
    const { send, sent } = recorder<SignInEvents>()
    const host = draw(() => <SignInScreen scope={scope} send={send} />)
    type(field(host, t("account.user")), "ana")
    type(field(host, t("account.password")), "petshop")

    setScope((s) => {
      s.busy = true
    })
    flush()
    const busy = button(host, t("account.signingIn"))
    expect(busy.disabled).toBe(true)
    click(busy)
    expect(sent).toEqual([])
  })

  test("goes to the recovery with the login typed so far", () => {
    const { send, sent } = recorder<SignInEvents>()
    const host = draw(() => <SignInScreen scope={DEMO} send={send} />)
    type(field(host, t("account.user")), "davi")
    click(button(host, t("account.forgot")))
    expect(sent).toEqual([{ event: "onForgot", args: ["davi"] }])
  })

  test("words the demonstration's hint: the password, and each user with their profile", () => {
    const { send } = recorder<SignInEvents>()
    const host = draw(() => <SignInScreen scope={DEMO} send={send} />)
    const hint = host.querySelector(`.${AccountSel.doorHint}`)!
    expect(hint.querySelector("b")?.textContent).toBe("petshop")
    expect(hint.textContent).toContain(`ana (${t("profiles.manager").toLowerCase()})`)
    expect(hint.textContent).toContain(`elisa (${t("profiles.cashier").toLowerCase()})`)
  })

  test("draws a login as text, never as markup", () => {
    const { send } = recorder<SignInEvents>()
    const scope: SignInState = { ...DEMO, demoUsers: [{ login: '<img src=x onerror="alert(1)">', profile: "MANAGER" }] }
    const host = draw(() => <SignInScreen scope={scope} send={send} />)
    const hint = host.querySelector(`.${AccountSel.doorHint}`)!
    expect(hint.querySelector("img")).toBeNull()
    expect(hint.textContent).toContain('<img src=x onerror="alert(1)">')
  })
})

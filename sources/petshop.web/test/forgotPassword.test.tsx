import { describe, expect, test } from "vitest"
import type { ForgotPasswordState } from "@root/generated/contract/presenter/account/forgot/ForgotPasswordScope"
import { type ForgotPasswordEvents, ForgotPasswordScreen } from "@root/views/account/ForgotPasswordView"
import { t } from "@root/i18n"
import { button, click, draw, field, recorder, type } from "./support"

describe("the recovery of a password", () => {
  test("starts with the login brought from the sign-in, and sends the one typed", () => {
    const { send, sent } = recorder<ForgotPasswordEvents>()
    const host = draw(() => <ForgotPasswordScreen scope={{ login: "davi", busy: false }} send={send} />)
    const login = field(host, t("account.user"))
    expect(login.value).toBe("davi")
    type(login, "carla")
    click(button(host, t("account.send")))
    expect(sent).toEqual([{ event: "onSend", args: ["carla"] }])
  })

  test("sends nothing without a login", () => {
    const { send } = recorder<ForgotPasswordEvents>()
    const host = draw(() => <ForgotPasswordScreen scope={{ login: "" }} send={send} />)
    expect(button(host, t("account.send")).disabled).toBe(true)
  })

  test("says the instructions were sent, with the login in it", () => {
    const { send } = recorder<ForgotPasswordEvents>()
    const scope: ForgotPasswordState = { login: "davi", sent: { key: "account.sent", args: { login: "davi" } } }
    const host = draw(() => <ForgotPasswordScreen scope={scope} send={send} />)
    expect(host.querySelector("[role=status]")?.textContent).toBe(t("account.sent", { login: "davi" }))
  })

  test("goes back to the sign-in", () => {
    const { send, sent } = recorder<ForgotPasswordEvents>()
    const host = draw(() => <ForgotPasswordScreen scope={{}} send={send} />)
    click(button(host, t("account.back")))
    expect(sent).toEqual([{ event: "onBack", args: [] }])
  })
})

// A user's dialog: their name, login (a new user's only), profile (not one's own), stores and a new password.
import { createEffect, createSignal, For, Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { SettingsUserEmitter, type SettingsUserState } from "@root/generated/contract/presenter/restricted/settings/user/SettingsUserScope"
import { Button, Checkbox, DialogFrame, Select, TextField } from "@root/components/ui"
import { t, tm } from "@root/i18n"
import { profileLabel } from "../schedule/labels"
import { typed } from "./labels"
import Sel from "./settings-sel"
import { Profile } from "@root/generated/contract/br/com/wdc/petshop/api/user/Profile"

export type SettingsUserEvents = Pick<
  SettingsUserEmitter,
  "onClose" | "name" | "login" | "onProfile" | "onUnit" | "onSave" | "onDelete"
>

export const PROFILES = Object.values(Profile)

export function SettingsUserScreen(props: { scope: SettingsUserState; send: SettingsUserEvents }): Element {
  const s = props.scope
  const send = props.send
  const isNew = () => s.userId == null
  const [name, setName] = typed(() => s.name ?? "")
  const [login, setLogin] = typed(() => s.login ?? "")
  // the password is the view's alone, sent with the save, ciphered; the scope says when to clear it
  const [password, setPassword] = createSignal("")
  createEffect(
    () => s.passwordResets,
    () => {
      setPassword("")
    },
  )
  const title = () => (isNew() ? t("settings.user.titleNew") : t("settings.user.title", { name: s.name ?? "" }))
  return (
    <DialogFrame title={title()} onClose={() => send.onClose()}>
      <form
        class={[Sel.flexCol, Sel.gap12]}
        onSubmit={(event) => {
          event.preventDefault()
          send.onSave(password())
        }}
      >
        <Show when={s.message}>
          <p class={s.messageIsError ? Sel.formError : Sel.notice} role={s.messageIsError ? "alert" : "status"}>
            {tm(s.message)}
          </p>
        </Show>
        <Show when={!s.loading} fallback={<p class={Sel.textSecondary}>{t("components.ui.loading")}</p>}>
          <div class={Sel.formGrid}>
            <TextField
              class={Sel.formSpan8}
              label={t("settings.user.name")}
              value={name()}
              onInput={(value) => {
                setName(value)
                send.name(value)
              }}
            />
            <TextField
              class={Sel.formSpan4}
              label={t("settings.user.login")}
              value={login()}
              readOnly={!isNew()}
              onInput={(value) => {
                setLogin(value)
                send.login(value)
              }}
            />
            <Select
              class={Sel.formSpan6}
              label={t("settings.user.profile")}
              options={PROFILES.map((id) => ({ value: id, label: profileLabel(id) }))}
              value={s.profile}
              onChange={(value) => send.onProfile(value)}
              disabled={!!s.isSelf}
            />
            <TextField
              class={Sel.formSpan6}
              type="password"
              label={t("settings.user.password")}
              value={password()}
              description={isNew() ? t("settings.user.passwordNew") : t("settings.user.passwordKeep")}
              onInput={(value) => {
                setPassword(value)
              }}
            />
          </div>
          <fieldset class={Sel.fieldset}>
            <legend class={Sel.fieldsetLegend}>{t("settings.user.units")}</legend>
            <div class={Sel.userUnits}>
              <For each={s.units ?? []}>
                {(unit) => (
                  <Checkbox label={unit.name ?? ""} checked={!!unit.checked} onChange={(on) => send.onUnit(unit.id ?? 0, on ? 1 : 0)} />
                )}
              </For>
            </div>
          </fieldset>
          <div class={Sel.formActions}>
            <Show when={!isNew() && !s.isSelf}>
              <Button variant="danger" onClick={() => send.onDelete()}>
                {t("settings.user.remove")}
              </Button>
            </Show>
            <div class={Sel.flex1} />
            <Button onClick={() => send.onClose()}>{t("common.cancel")}</Button>
            <Button type="submit" variant="primary" disabled={!!s.saving}>
              {s.saving ? t("settings.saving") : t("settings.save")}
            </Button>
          </div>
        </Show>
      </form>
    </DialogFrame>
  )
}

export function SettingsUserView(props: ViewProps) {
  return <SettingsUserScreen {...bridge.bindView(props, SettingsUserEmitter)} />
}

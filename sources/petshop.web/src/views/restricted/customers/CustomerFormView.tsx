// The customer form, in the registration's dialog and on the record's Data tab: identification, the address (a
// component), the unit, who referred them (a component) and the offers. Each field is the view's while the user
// types and goes to the presentation as it is typed; what the presentation writes back (cleaned, shown again) comes
// into the field.
import { Show, createEffect, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  CustomerFormEmitter,
  type CustomerFormState,
} from "@root/generated/contract/presenter/restricted/customers/form/CustomerFormScope"
import { Button, Checkbox, createTyped, Fieldset, Select, TextField } from "@root/components/ui"
import { formatCpf, formatPhone } from "@root/format"
import { t, tm } from "@root/i18n"
import { type Draw, drawView } from "../../draw"
import Sel from "./customers-sel"

export type CustomerFormEvents = Pick<
  CustomerFormEmitter,
  | "name"
  | "cpf"
  | "phone"
  | "phone2"
  | "email"
  | "marketing"
  | "unitId"
  | "onSave"
  | "onCancel"
>


export function CustomerFormScreen(props: { scope: CustomerFormState; send: CustomerFormEvents; draw: Draw }): Element {
  const s = props.scope
  const send = props.send
  const [name, inputName] = createTyped(() => s.name ?? "", send.name)
  const [cpf, inputCpf] = createTyped(() => formatCpf(s.cpf), send.cpf)
  const [email, inputEmail] = createTyped(() => s.email ?? "", send.email)
  const [phone, inputPhone] = createTyped(() => formatPhone(s.phone), send.phone)
  const [phone2, inputPhone2] = createTyped(() => formatPhone(s.phone2), send.phone2)
  const units = () => (s.units ?? []).map((unit) => ({ value: String(unit.id), label: `${unit.name} (${unit.state})` }))
  const error = (message: CustomerFormState["nameError"]) => (message ? tm(message) : undefined)
  return (
    <form
      class={[Sel.flexCol, Sel.gap12, Sel.form]}
      onSubmit={(event) => {
        event.preventDefault()
        if (!s.readOnly) send.onSave()
      }}
    >
      <Fieldset legend={t("customers.form.identification")}>
        <div class={Sel.formGrid}>
          <TextField
            class={Sel.formSpan6}
            label={t("customers.form.fullName")}
            value={name()}
            onInput={inputName}
            readOnly={s.readOnly}
            error={error(s.nameError)}
          />
          <TextField
            class={Sel.formSpan3}
            label={t("customers.form.cpf")}
            value={cpf()}
            onInput={inputCpf}
            readOnly={s.readOnly}
            error={error(s.cpfError)}
          />
          <TextField
            class={Sel.formSpan3}
            label={t("customers.form.email")}
            type="email"
            value={email()}
            onInput={inputEmail}
            readOnly={s.readOnly}
            error={error(s.emailError)}
          />
          <TextField
            class={Sel.formSpan3}
            label={t("customers.form.phone")}
            type="tel"
            value={phone()}
            onInput={inputPhone}
            readOnly={s.readOnly}
            error={error(s.phoneError)}
          />
          <TextField
            class={Sel.formSpan3}
            label={t("customers.form.phone2")}
            type="tel"
            value={phone2()}
            onInput={inputPhone2}
            readOnly={s.readOnly}
            error={error(s.phone2Error)}
          />
        </div>
      </Fieldset>
      <Show when={s.addressViewId}>
        <Fieldset legend={t("customers.form.address")}>{props.draw(s.addressViewId)}</Fieldset>
      </Show>
      <Fieldset legend={t("customers.form.relationship")}>
        <div class={Sel.formGrid}>
          <Select
            class={Sel.formSpan4}
            label={t("customers.form.unit")}
            options={units()}
            value={s.unitId === undefined || s.unitId === null ? undefined : String(s.unitId)}
            onChange={(value) => send.unitId(Number(value))}
            disabled={s.readOnly}
          />
          <div class={Sel.formSpan8}>{props.draw(s.referrerViewId)}</div>
          <Checkbox
            class={Sel.formSpan12}
            label={t("customers.form.marketing")}
            checked={!!s.marketing}
            onChange={(checked) => send.marketing(checked)}
            disabled={s.readOnly}
          />
        </div>
      </Fieldset>
      <Show when={s.error}>
        <p class={Sel.formError} role="alert">
          {tm(s.error?.message)}
        </p>
      </Show>
      <Show when={!s.readOnly}>
        <div class={Sel.formActions}>
          <Button disabled={s.saving} onClick={() => send.onCancel()}>
            {t("common.cancel")}
          </Button>
          <Button type="submit" variant="primary" disabled={s.saving || !s.dirty}>
            {s.saving ? t("customers.saving") : t("common.save")}
          </Button>
        </div>
      </Show>
    </form>
  )
}

export function CustomerFormView(props: ViewProps): Element {
  return <CustomerFormScreen {...bridge.bindView(props, CustomerFormEmitter)} draw={drawView} />
}

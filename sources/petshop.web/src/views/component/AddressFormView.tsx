// The address: the CEP (which looks the city up), street, number, district and complement. Each field is the view's
// while the user types, and goes to the presentation as it is typed; what the presentation writes (a CEP looked up, an
// address shown) comes back into the field.
import { Show, createEffect, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { AddressFormEmitter, type AddressFormState } from "@root/generated/contract/component/address/AddressFormScope"
import { TextField } from "@root/components/ui"
import { formatCep } from "@root/format"
import { t, tm } from "@root/i18n"
import Sel from "./component-sel"

export type AddressFormEvents = Pick<
  AddressFormEmitter,
  "onSyncCep" | "onSyncStreet" | "onSyncNumber" | "onSyncComplement" | "onSyncDistrict" | "onLookup"
>

/** A field the user types into: its text, from the scope's whenever the scope's changes. */
function typed(from: () => string | undefined) {
  const [value, setValue] = createSignal(from() ?? "")
  createEffect(
    () => from() ?? "",
    (next) => {
      setValue(next)
    },
  )
  return [value, setValue] as const
}

export function AddressFormScreen(props: { scope: AddressFormState; send: AddressFormEvents }): Element {
  const s = props.scope
  const send = props.send
  const [cep, setCep] = typed(() => formatCep(s.cep))
  const [street, setStreet] = typed(() => s.street)
  const [number, setNumber] = typed(() => s.number)
  const [district, setDistrict] = typed(() => s.district)
  const [complement, setComplement] = typed(() => s.complement)
  const city = () => (s.city ? `${s.city}/${s.state ?? ""}` : "")
  return (
    <div class={Sel.formGrid}>
      <TextField
        class={Sel.formSpan3}
        label={t("components.address.cep")}
        value={cep()}
        onInput={(value) => {
          setCep(value)
          send.onSyncCep(value)
        }}
        onEnter={() => send.onLookup()}
        readOnly={s.readOnly}
        error={s.cepError ? tm(s.cepError) : undefined}
        placeholder="00000-000"
      />
      <div class={[Sel.formSpan9, Sel.addressCity]}>
        <Show when={s.looking} fallback={<strong>{city()}</strong>}>
          <span class={Sel.textSecondary}>{t("components.address.looking")}</span>
        </Show>
      </div>
      <TextField
        class={Sel.formSpan9}
        label={t("components.address.street")}
        value={street()}
        onInput={(value) => {
          setStreet(value)
          send.onSyncStreet(value)
        }}
        readOnly={s.readOnly}
        error={s.streetError ? tm(s.streetError) : undefined}
      />
      <TextField
        class={Sel.formSpan3}
        label={t("components.address.number")}
        value={number()}
        onInput={(value) => {
          setNumber(value)
          send.onSyncNumber(value)
        }}
        readOnly={s.readOnly}
        error={s.numberError ? tm(s.numberError) : undefined}
      />
      <TextField
        class={Sel.formSpan6}
        label={t("components.address.district")}
        value={district()}
        onInput={(value) => {
          setDistrict(value)
          send.onSyncDistrict(value)
        }}
        readOnly={s.readOnly}
      />
      <TextField
        class={Sel.formSpan6}
        label={t("components.address.complement", {
          length: String(complement().length),
          max: String(s.complementMax ?? 80),
        })}
        value={complement()}
        onInput={(value) => {
          setComplement(value)
          send.onSyncComplement(value)
        }}
        readOnly={s.readOnly}
        placeholder={t("components.address.complementHint")}
      />
    </div>
  )
}

export function AddressFormView(props: ViewProps): Element {
  return <AddressFormScreen {...bridge.bindView(props, AddressFormEmitter)} />
}

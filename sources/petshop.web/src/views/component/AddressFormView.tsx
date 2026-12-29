// The address: the CEP (which looks the city up), street, number, district and complement. Each field shows the
// scope's value and goes to the presentation as it is typed (framework ADR 0127); what the presentation writes (a CEP
// cut to its digits, an address looked up) is what it shows.
import { Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { AddressFormEmitter, type AddressFormState } from "@root/generated/contract/component/address/AddressFormScope"
import { TextField } from "@root/components/ui"
import { formatCep } from "@root/format"
import { t, tm } from "@root/i18n"
import Sel from "./component-sel"

export type AddressFormEvents = Pick<
  AddressFormEmitter,
  "cep" | "street" | "number" | "complement" | "district" | "onLookup"
>

export function AddressFormScreen(props: { scope: AddressFormState; send: AddressFormEvents }): Element {
  const s = props.scope
  const send = props.send
  const city = () => (s.city ? `${s.city}/${s.state ?? ""}` : "")
  return (
    <div class={Sel.formGrid}>
      <TextField
        class={Sel.formSpan3}
        label={t("components.address.cep")}
        value={formatCep(s.cep)}
        onInput={send.cep}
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
        value={s.street ?? ""}
        onInput={send.street}
        readOnly={s.readOnly}
        error={s.streetError ? tm(s.streetError) : undefined}
      />
      <TextField
        class={Sel.formSpan3}
        label={t("components.address.number")}
        value={s.number ?? ""}
        onInput={send.number}
        readOnly={s.readOnly}
        error={s.numberError ? tm(s.numberError) : undefined}
      />
      <TextField
        class={Sel.formSpan6}
        label={t("components.address.district")}
        value={s.district ?? ""}
        onInput={send.district}
        readOnly={s.readOnly}
      />
      <TextField
        class={Sel.formSpan6}
        label={t("components.address.complement", {
          length: String((s.complement ?? "").length),
          max: String(s.complementMax ?? 80),
        })}
        value={s.complement ?? ""}
        onInput={send.complement}
        readOnly={s.readOnly}
        placeholder={t("components.address.complementHint")}
      />
    </div>
  )
}

export function AddressFormView(props: ViewProps): Element {
  return <AddressFormScreen {...bridge.bindView(props, AddressFormEmitter)} />
}

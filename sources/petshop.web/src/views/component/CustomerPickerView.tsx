// The customer picker: a search by name, CPF or phone, or the customer chosen with an "x" to clear it.
import { type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  CustomerPickerEmitter,
  type CustomerPickerState,
} from "@root/generated/contract/component/customerpicker/CustomerPickerScope"
import type { CustomerOption } from "@root/generated/contract/component/customerpicker/CustomerOption"
import { Autocomplete } from "@root/components/ui"
import { formatCpf, formatPhone } from "@root/format"
import { tm } from "@root/i18n"

export type CustomerPickerEvents = Pick<CustomerPickerEmitter, "onSearch" | "onPick" | "onClear">

/** A customer's option: "Name · 123.456.789-09", or with the phone when there is no CPF. */
export function customerLabel(option: CustomerOption): string {
  const extra = option.cpf ? formatCpf(option.cpf) : option.phone ? formatPhone(option.phone) : ""
  return extra ? `${option.name ?? ""} · ${extra}` : (option.name ?? "")
}

export function CustomerPickerScreen(props: { scope: CustomerPickerState; send: CustomerPickerEvents }): Element {
  const s = props.scope
  return (
    <Autocomplete
      class="customer-picker"
      label={tm(s.caption)}
      placeholder={tm(s.placeholder)}
      selectedLabel={s.selected ? customerLabel(s.selected) : undefined}
      options={(s.options ?? []).map((option) => ({ id: option.id ?? 0, label: customerLabel(option) }))}
      searched={s.searched}
      loading={s.loading}
      onSearch={(text) => props.send.onSearch(text)}
      onPick={(id) => props.send.onPick(id)}
      onClear={() => props.send.onClear()}
      readOnly={s.readOnly}
      error={s.errorMessage ? tm(s.errorMessage) : undefined}
    />
  )
}

export function CustomerPickerView(props: ViewProps): Element {
  return <CustomerPickerScreen {...bridge.bindView(props, CustomerPickerEmitter)} />
}

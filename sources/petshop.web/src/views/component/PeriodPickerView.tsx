// The period picker: "Last 30 days", in a select; the presentation keeps the period and is told the choice.
import { type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  PeriodPickerEmitter,
  type PeriodPickerState,
} from "@root/generated/contract/component/periodpicker/PeriodPickerScope"
import { Select } from "@root/components/ui"
import { t, tm, type MessageKey } from "@root/i18n"

export type PeriodPickerEvents = Pick<PeriodPickerEmitter, "onPick">

/** A period's code, as its catalog key names it (pet shop conventions: `7d` → `days7`). */
const NAMES: Record<string, string> = {
  today: "today",
  "7d": "days7",
  "30d": "days30",
  month: "month",
  "90d": "days90",
  "6m": "months6",
}

/** The name of a period, by its code. */
export function periodLabel(code: string): string {
  const name = NAMES[code]
  return name ? t(`components.period.${name}` as MessageKey) : code
}

export function PeriodPickerScreen(props: { scope: PeriodPickerState; send: PeriodPickerEvents }): Element {
  const s = props.scope
  const caption = () => (s.caption ? tm(s.caption) : undefined)
  return (
    <Select
      class="period-picker"
      label={caption()}
      ariaLabel={caption() ? undefined : t("components.period.aria")}
      options={(s.options ?? []).map((code) => ({ value: code, label: periodLabel(code) }))}
      value={s.period || undefined}
      onChange={(code) => props.send.onPick(code)}
    />
  )
}

export function PeriodPickerView(props: ViewProps): Element {
  return <PeriodPickerScreen {...bridge.bindView(props, PeriodPickerEmitter)} />
}

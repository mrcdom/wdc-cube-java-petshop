// The period picker: "Last 30 days", in a select; the presentation keeps the period and is told the choice.
import { type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  PeriodPickerEmitter,
  type PeriodPickerState,
} from "@root/generated/contract/component/periodpicker/PeriodPickerScope"
import { Select } from "@root/components/ui"
import { type MessageKey, segmentOf, t, tm } from "@root/i18n"
import { Period } from "@root/generated/contract/component/periodpicker/Period"

export type PeriodPickerEvents = Pick<PeriodPickerEmitter, "onPick">

/** The name of a period: `components.period.<the constant's camelCase>` (`DAYS7` → `days7`). */
export function periodLabel(period: Period): string {
  return t(`components.period.${segmentOf(period)}` as MessageKey)
}

export function PeriodPickerScreen(props: { scope: PeriodPickerState; send: PeriodPickerEvents }): Element {
  const s = props.scope
  const caption = () => (s.caption ? tm(s.caption) : undefined)
  return (
    <Select
     
      label={caption()}
      ariaLabel={caption() ? undefined : t("components.period.aria")}
      options={(s.options ?? []).map((period) => ({ value: period, label: periodLabel(period) }))}
      value={s.period ?? undefined}
      onChange={(code) => props.send.onPick(code)}
    />
  )
}

export function PeriodPickerView(props: ViewProps): Element {
  return <PeriodPickerScreen {...bridge.bindView(props, PeriodPickerEmitter)} />
}

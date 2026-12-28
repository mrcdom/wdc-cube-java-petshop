// The store's hours and holidays: a row per weekday, open or closed with its times; a calendar marks the holidays,
// and the coming ones are listed.
import { For, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { HoursSectionEmitter, type HoursSectionState } from "@root/generated/contract/presenter/restricted/settings/HoursSectionScope"
import { Button, Card, Checkbox, MiniCalendar } from "@root/components/ui"
import { formatDate } from "@root/format"
import { t } from "@root/i18n"
import { weekdayLabel } from "./labels"
import { SectionFrame } from "./SectionFrame"
import Sel from "./settings-sel"

export type HoursSectionEvents = Pick<
  HoursSectionEmitter,
  "onRetry" | "onSyncOpen" | "onSyncStart" | "onSyncEnd" | "onToggleHoliday" | "onSave"
>

/** Today, YYYY-MM-DD, by the reader's clock. */
export function todayIso(now = new Date()): string {
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, "0")}-${String(now.getDate()).padStart(2, "0")}`
}

export function HoursSectionScreen(props: { scope: HoursSectionState; send: HoursSectionEvents; today?: string }): Element {
  const s = props.scope
  const send = props.send
  const today = () => props.today ?? todayIso()
  const upcoming = () => (s.holidays ?? []).filter((day) => day >= today())
  return (
    <SectionFrame scope={s} onRetry={() => send.onRetry()}>
      <div class={Sel.hoursLayout}>
        <Card title={t("settings.hours.title")}>
          <table class={Sel.hours}>
            <tbody>
              <For each={s.days ?? []}>
                {(day) => (
                  <tr>
                    <th>{weekdayLabel(day.weekday)}</th>
                    <td>
                      <Checkbox
                        label={t("settings.hours.open")}
                        checked={!!day.open}
                        onChange={(on) => send.onSyncOpen(day.weekday ?? 0, on ? 1 : 0)}
                      />
                    </td>
                    <td>
                      <input
                        class={Sel.input}
                        type="time"
                        aria-label={t("settings.hours.opens", { day: weekdayLabel(day.weekday) })}
                        value={day.start ?? ""}
                        disabled={!day.open}
                        onInput={(e) => send.onSyncStart(day.weekday ?? 0, e.currentTarget.value)}
                      />
                    </td>
                    <td class={Sel.textSecondary}>{t("settings.hours.to")}</td>
                    <td>
                      <input
                        class={Sel.input}
                        type="time"
                        aria-label={t("settings.hours.closes", { day: weekdayLabel(day.weekday) })}
                        value={day.end ?? ""}
                        disabled={!day.open}
                        onInput={(e) => send.onSyncEnd(day.weekday ?? 0, e.currentTarget.value)}
                      />
                    </td>
                  </tr>
                )}
              </For>
            </tbody>
          </table>
        </Card>
        <Card title={t("settings.hours.holidays")}>
          <p class={Sel.textSecondary}>{t("settings.hours.holidaysHint")}</p>
          <MiniCalendar
            value=""
            today={today()}
            highlight={(iso) => (s.holidays ?? []).includes(iso)}
            onPick={(iso) => send.onToggleHoliday(iso)}
          />
          <div class={[Sel.chips, Sel.holidayChips]}>
            <For each={upcoming()}>
              {(day) => (
                <span class={Sel.chip}>
                  {formatDate(day)}
                  <button
                    type="button"
                    class={Sel.chipRemove}
                    aria-label={t("settings.hours.removeHoliday", { date: formatDate(day) })}
                    onClick={() => send.onToggleHoliday(day)}
                  >
                    ×
                  </button>
                </span>
              )}
            </For>
          </div>
        </Card>
      </div>
      <div class={Sel.formActions}>
        <Button variant="primary" disabled={!!s.saving} onClick={() => send.onSave()}>
          {s.saving ? t("settings.saving") : t("settings.save")}
        </Button>
      </div>
    </SectionFrame>
  )
}

export function HoursSectionView(props: ViewProps) {
  return <HoursSectionScreen {...bridge.bindView(props, HoursSectionEmitter)} />
}

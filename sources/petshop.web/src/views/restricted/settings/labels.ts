// The settings' words and what their views share: the sections, the weekdays, a field the user types into.
import { createEffect, createSignal } from "solid-js"
import { t, type MessageKey } from "@root/i18n"

/** The sections, in the list's order. */
export const SECTIONS = ["unit", "hours", "users", "appearance"]

export const sectionLabel = (id: string) => t(`settings.section.${id}.label` as MessageKey)

export const sectionNote = (id: string) => t(`settings.section.${id}.note` as MessageKey)

/** A weekday: 0 is Sunday. */
export const weekdayLabel = (weekday: number | undefined) => t(`settings.hours.weekdays.d${weekday ?? 0}` as MessageKey)

/** A field the user types into: its text, from the scope's whenever the scope's changes. */
export function typed(from: () => string) {
  const [value, setValue] = createSignal(from())
  createEffect(from, (next) => {
    setValue(next)
  })
  return [value, setValue] as const
}

// A new booking, in a dialog: the wizard customer (the picker), pet, services, a free time, and the confirmation, the
// steps not reached locked. What is typed is the view's (the "from" filter and the notes go as typed).
import { For, Show, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  ScheduleNewEmitter,
  type ScheduleNewState,
} from "@root/generated/contract/presenter/restricted/schedule/newvisit/ScheduleNewScope"
import { Button, Checkbox, DateField, DialogFrame, Select, TextField } from "@root/components/ui"
import { formatMoney, formatPhone } from "@root/format"
import { t, tm } from "@root/i18n"
import { type Draw, drawView } from "../../draw"
import { kindLabel, sizeCodeLabel } from "../pets/labels"
import { formatMinutes } from "../services/labels"
import { isoOf, longDateLabel, rangeLabel, teamLabel } from "./labels"
import Sel from "./schedule-sel"

export type ScheduleNewEvents = Pick<
  ScheduleNewEmitter,
  | "onClose"
  | "onStep"
  | "onPickPet"
  | "onToggleService"
  | "onPickDate"
  | "onPickProfessional"
  | "onSyncFromTime"
  | "onPickSlot"
  | "onSyncNotes"
  | "onConfirm"
>

/** The steps, in their order. */
const STEPS = ["customer", "pet", "services", "time", "confirm"] as const

/** The longest notes (the actions' own). */
export const NOTES_MAX = 500

/** All: the professionals' first option. */
const ALL = "*" as const

/** The services chosen, in the order offered. */
export function chosenOf(s: ScheduleNewState) {
  return (s.serviceChoices ?? []).filter((choice) => (s.services ?? []).includes(choice.id ?? 0))
}

/** "2 services · 1h 30min · R$ 120.00". */
export function servicesSummaryOf(s: ScheduleNewState): string {
  const chosen = chosenOf(s)
  if (!chosen.length) return t("schedule.new.noServices")
  const minutes = chosen.reduce((sum, choice) => sum + (choice.minutes ?? 0), 0)
  const price = chosen.reduce((sum, choice) => sum + (choice.price ?? 0), 0)
  return `${t("schedule.new.services", { count: String(chosen.length) })} · ${formatMinutes(minutes)} · ${formatMoney(price)}`
}

/** The confirmation's summary: label and value. */
export function summaryRowsOf(s: ScheduleNewState): [string, string][] {
  const pet = (s.pets ?? []).find((each) => each.id === s.pet)
  const chosen = chosenOf(s)
  const customer = s.customerName ? `${s.customerName}${s.customerPhone ? ` · ${formatPhone(s.customerPhone)}` : ""}` : ""
  return [
    [t("schedule.new.summary.customer"), customer],
    [
      t("schedule.new.summary.pet"),
      pet
        ? t("schedule.new.petSummary", {
            name: pet.name ?? "",
            species: pet.speciesName ?? "",
            breed: pet.breedName ? `, ${pet.breedName}` : "",
            size: sizeCodeLabel(pet.size),
          })
        : "",
    ],
    [t("schedule.new.summary.services"), chosen.map((choice) => choice.name).join(" + ")],
    [t("schedule.new.summary.when"), s.start ? `${longDateLabel(s.start)}, ${rangeLabel(s.start, s.end)}` : ""],
    [t("schedule.new.summary.professional"), s.professionalName ?? ""],
    [t("schedule.new.summary.price"), formatMoney(chosen.reduce((sum, choice) => sum + (choice.price ?? 0), 0))],
  ]
}

export function ScheduleNewScreen(props: { scope: ScheduleNewState; send: ScheduleNewEvents; draw: Draw }): Element {
  const s = props.scope
  const send = props.send
  const step = () => s.step ?? 1
  const reachable = () => s.reachable ?? 1
  const [fromTime, setFromTime] = createSignal(s.fromTime ?? "")
  const [notes, setNotes] = createSignal(s.notes ?? "")
  const tooLong = () => notes().length > NOTES_MAX
  return (
    <DialogFrame title={t("schedule.new.title")} size="lg" onClose={() => send.onClose()}>
      <div class={Sel.wizard}>
        <nav class={Sel.wizardSteps} aria-label={t("schedule.new.stepsAria")}>
          <span class={Sel.fieldLabel}>{t("schedule.new.youAreAt")}</span>
          <ol>
            <For each={STEPS}>
              {(key, index) => {
                const n = () => index() + 1
                return (
                  <li>
                    <button
                      type="button"
                      class={[Sel.wizardStep, n() === step() && Sel.wizardStepOn, n() < step() && Sel.wizardStepDone]}
                      disabled={n() > reachable()}
                      aria-current={n() === step() ? "step" : undefined}
                      onClick={() => send.onStep(n())}
                    >
                      <span class={Sel.wizardMark}>{n() < step() ? "✓" : n()}</span>
                      {t(`schedule.new.steps.${key}`)}
                    </button>
                  </li>
                )
              }}
            </For>
          </ol>
        </nav>
        <div class={[Sel.wizardBody, Sel.flexCol, Sel.gap12]}>
          <Show when={s.error}>
            <p class={Sel.formError} role="alert">
              {tm(s.error)}
            </p>
          </Show>
          <Show when={step() === 1}>
            <h3 class={Sel.wizardTitle}>{t("schedule.new.whoCustomer")}</h3>
            {props.draw(s.customerPickerViewId)}
          </Show>
          <Show when={step() === 2}>
            <h3 class={Sel.wizardTitle}>{t("schedule.new.whichPet")}</h3>
            <Show when={!s.loadingPets} fallback={<p class={Sel.textSecondary}>{t("schedule.new.loadingPets")}</p>}>
              <Show when={s.pets?.length} fallback={<p class={Sel.textSecondary}>{t("schedule.new.noPets")}</p>}>
                <div class={Sel.petChoices} role="radiogroup" aria-label={t("schedule.new.pet")}>
                  <For each={s.pets ?? []}>
                    {(pet) => (
                      <button
                        type="button"
                        role="radio"
                        aria-checked={pet.id === s.pet ? "true" : "false"}
                        class={[Sel.petChoice, pet.id === s.pet && Sel.petChoiceOn]}
                        onClick={() => send.onPickPet(pet.id ?? 0)}
                      >
                        <img src={bridge.downloadUrl(pet.picture) ?? ""} alt="" />
                        <strong>
                          {pet.name} {pet.sex === "F" ? "♀" : "♂"}
                        </strong>
                        <span class={Sel.textSecondary}>{[kindLabel(pet), sizeCodeLabel(pet.size)].filter(Boolean).join(" · ")}</span>
                      </button>
                    )}
                  </For>
                </div>
              </Show>
            </Show>
          </Show>
          <Show when={step() === 3}>
            <h3 class={Sel.wizardTitle}>{t("schedule.new.whichServices")}</h3>
            <div class={Sel.serviceChoices}>
              <For each={s.serviceChoices ?? []}>
                {(choice) => (
                  <Checkbox
                    label={`${choice.name} · ${formatMinutes(choice.minutes)} · ${formatMoney(choice.price)}`}
                    checked={(s.services ?? []).includes(choice.id ?? 0)}
                    onChange={() => send.onToggleService(choice.id ?? 0)}
                  />
                )}
              </For>
            </div>
            <Show when={s.mixedTeams?.length}>
              <p class={Sel.formError} role="alert">
                {t("schedule.new.oneTeam", { teams: (s.mixedTeams ?? []).map(teamLabel).join(t("schedule.team.and")) })}
              </p>
            </Show>
            <strong>{servicesSummaryOf(s)}</strong>
          </Show>
          <Show when={step() === 4}>
            <h3 class={Sel.wizardTitle}>{t("schedule.new.when")}</h3>
            <div class={[Sel.flexItemsCenter, Sel.gap8, Sel.slotFilters]}>
              <DateField
                label={t("schedule.new.date")}
                value={s.date ?? ""}
                min={s.today}
                onChange={(date) => date && send.onPickDate(isoOf(date))}
              />
              <Select
                label={t("schedule.new.professional")}
                options={[
                  { value: ALL, label: t("schedule.allProfessionals") },
                  ...(s.professionalChoices ?? []).map((choice) => ({ value: String(choice.id), label: choice.name ?? "" })),
                ]}
                value={s.professionalFilter ? String(s.professionalFilter) : ALL}
                onChange={(value) => send.onPickProfessional(value === ALL ? 0 : Number(value))}
              />
              <TextField
                class={Sel.slotFrom}
                label={t("schedule.new.from")}
                placeholder={t("schedule.new.fromPlaceholder")}
                value={fromTime()}
                onInput={(value) => {
                  setFromTime(value)
                  send.onSyncFromTime(value)
                }}
              />
            </div>
            <span class={Sel.textSecondary}>{s.date ? longDateLabel(s.date) : ""}</span>
            <Show when={s.slotsNote}>
              <p class={Sel.notice}>{tm(s.slotsNote)}</p>
            </Show>
            <Show when={!s.slotsLoading} fallback={<p class={Sel.textSecondary}>{t("schedule.new.searchingSlots")}</p>}>
              <div class={Sel.slotGroups}>
                <For each={s.slotGroups ?? []}>
                  {(group) => (
                    <div>
                      <div class={Sel.fieldLabel}>
                        {group.professionalName} · {t("schedule.new.slots", { count: String(group.starts?.length ?? 0) })}
                      </div>
                      <div class={Sel.slots}>
                        <For each={group.starts ?? []}>
                          {(start) => (
                            <button
                              type="button"
                              class={[Sel.slot, start === s.start && group.professionalId === s.professional && Sel.slotOn]}
                              onClick={() => send.onPickSlot(group.professionalId ?? 0, start)}
                            >
                              {start.slice(11, 16)}
                            </button>
                          )}
                        </For>
                      </div>
                    </div>
                  )}
                </For>
              </div>
            </Show>
          </Show>
          <Show when={step() === 5}>
            <h3 class={Sel.wizardTitle}>{t("schedule.new.review")}</h3>
            <dl class={Sel.summaryRows}>
              <For each={summaryRowsOf(s)}>
                {([label, value]) => (
                  <>
                    <dt>{label}</dt>
                    <dd>{value || "—"}</dd>
                  </>
                )}
              </For>
            </dl>
            <TextField
              label={t("schedule.new.notes")}
              multiline
              value={notes()}
              onInput={(value) => {
                setNotes(value)
                send.onSyncNotes(value)
              }}
              description={`${notes().length}/${NOTES_MAX}`}
              error={tooLong() ? t("schedule.new.tooLong") : undefined}
            />
          </Show>
          <div class={[Sel.formActions, Sel.wizardActions]}>
            <Button onClick={() => send.onClose()}>{t("schedule.new.cancel")}</Button>
            <div class={Sel.flex1} />
            <Show when={step() > 1}>
              <Button icon="chevron-left" onClick={() => send.onStep(step() - 1)}>
                {t("schedule.new.back")}
              </Button>
            </Show>
            <Show
              when={step() < STEPS.length}
              fallback={
                <Button
                  variant="primary"
                  disabled={reachable() < 5 || !!s.saving || tooLong()}
                  onClick={() => send.onConfirm()}
                >
                  {s.saving ? t("schedule.new.booking") : t("schedule.new.book")}
                </Button>
              }
            >
              <Button variant="primary" disabled={reachable() <= step()} onClick={() => send.onStep(step() + 1)}>
                {t("schedule.new.next")}
              </Button>
            </Show>
          </div>
        </div>
      </div>
    </DialogFrame>
  )
}

export function ScheduleNewView(props: ViewProps) {
  return <ScheduleNewScreen {...bridge.bindView(props, ScheduleNewEmitter)} draw={drawView} />
}

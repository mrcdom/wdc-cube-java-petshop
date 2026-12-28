// A visit, in a dialog over the schedule: the pet, the time, the services and the price, the statuses it goes to next,
// its timeline (the most recent first) and its notes.
import { For, Show, createEffect, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  ScheduleVisitEmitter,
  type ScheduleVisitState,
} from "@root/generated/contract/presenter/restricted/schedule/visit/ScheduleVisitScope"
import { Button, DialogFrame, TextField } from "@root/components/ui"
import { formatDateTime, formatMoney } from "@root/format"
import { t, tm } from "@root/i18n"
import { formatMinutes } from "../services/labels"
import { actionLabel, longDateLabel, pillClass, rangeLabel, statusLabel } from "./labels"
import { NOTES_MAX } from "./ScheduleNewView"
import Sel from "./schedule-sel"

export type ScheduleVisitEvents = Pick<
  ScheduleVisitEmitter,
  "onClose" | "onAdvance" | "onSaveNotes" | "onSyncNotes" | "onOpenPet" | "onRetry"
>

/** Minutes from midnight of a `YYYY-MM-DDTHH:MM`. */
const minuteOf = (time: string) => Number(time.slice(11, 13)) * 60 + Number(time.slice(14, 16))

/** "Friday, December 4, 2026 · 09:00 – 10:00 (1h)". */
export function whenLabelOf(start: string | undefined, end: string | undefined): string {
  if (!start || !end) return ""
  return `${longDateLabel(start)} · ${rangeLabel(start, end)} (${formatMinutes(minuteOf(end) - minuteOf(start))})`
}

export function ScheduleVisitScreen(props: { scope: ScheduleVisitState; send: ScheduleVisitEvents }): Element {
  const s = props.scope
  const send = props.send
  // the draft is the view's while typed; a visit saved or read again brings the presentation's
  const [notes, setNotes] = createSignal(s.notesDraft ?? "")
  createEffect(
    () => s.notesDraft ?? "",
    (draft) => {
      setNotes(draft)
    },
  )
  const changed = () => notes().trim() !== (s.notes ?? "").trim()
  const tooLong = () => notes().length > NOTES_MAX
  return (
    <DialogFrame title={t("schedule.visit.titleId", { id: String(s.visit ?? "") })} size="md" onClose={() => send.onClose()}>
      <div class={[Sel.flexCol, Sel.gap12]}>
        <Show when={s.failure}>
          <p class={Sel.formError} role="alert">
            {tm(s.failure)}{" "}
            <Button size="sm" onClick={() => send.onRetry()}>
              {t("schedule.retry")}
            </Button>
          </p>
        </Show>
        <Show when={s.start} fallback={<p class={Sel.textSecondary}>{s.loading ? t("schedule.loading") : ""}</p>}>
          <div class={Sel.visitHead} style={{ "--card": s.color ?? "#888888" }}>
            <Show when={s.picture}>
              <img class={Sel.visitPhoto} src={bridge.downloadUrl(s.picture) ?? ""} alt="" />
            </Show>
            <div class={[Sel.flexCol, Sel.gap12, Sel.visitHeadText]}>
              <div class={[Sel.flexItemsCenter, Sel.gap8]}>
                <strong class={Sel.visitHeadPet}>{s.petName}</strong>
                <span class={[Sel.pill, pillClass(s.status)]}>{statusLabel(s.status)}</span>
              </div>
              <span>{whenLabelOf(s.start, s.end)}</span>
              <span class={Sel.textSecondary}>
                {(s.serviceNames ?? []).join(" + ")} · {s.professionalName} ·{" "}
                {t("schedule.visit.customer", { name: s.customerName ?? "" })} · {formatMoney(s.price)}
              </span>
            </div>
            <div class={Sel.flex1} />
            <Button size="sm" onClick={() => send.onOpenPet()}>
              {t("schedule.visit.petRecord")}
            </Button>
          </div>
          <Show when={s.canEdit && s.steps?.length}>
            <div class={[Sel.flexItemsCenter, Sel.gap8, Sel.visitSteps]}>
              <For each={s.steps ?? []}>
                {(step) => (
                  <Button
                    variant={step === "CANCELLED" ? "danger" : "primary"}
                    size="sm"
                    disabled={!!s.saving}
                    onClick={() => send.onAdvance(step)}
                  >
                    {actionLabel(step)}
                  </Button>
                )}
              </For>
            </div>
          </Show>
          <div>
            <div class={Sel.fieldLabel}>{t("schedule.visit.timeline")}</div>
            <ol class={Sel.timeline}>
              <For each={s.timeline ?? []}>
                {(item) => (
                  <li>
                    <span class={[Sel.pill, pillClass(item.status)]}>{statusLabel(item.status)}</span>
                    <span>{formatDateTime(item.at)}</span>
                    <span class={Sel.textSecondary}>{item.who}</span>
                    <Show when={item.note}>
                      <span class={Sel.timelineNote}>{item.note}</span>
                    </Show>
                  </li>
                )}
              </For>
            </ol>
          </div>
          <TextField
            label={t("schedule.visit.notes")}
            multiline
            readOnly={!s.canEdit}
            value={notes()}
            onInput={(value) => {
              setNotes(value)
              send.onSyncNotes(value)
            }}
            description={`${notes().length}/${NOTES_MAX}`}
            error={tooLong() ? t("schedule.new.tooLong") : undefined}
          />
          <div class={Sel.formActions}>
            <Show when={s.canEdit}>
              <Button disabled={!changed() || tooLong() || !!s.saving} onClick={() => send.onSaveNotes()}>
                {t("schedule.visit.saveNotes")}
              </Button>
            </Show>
            <Button variant="primary" onClick={() => send.onClose()}>
              {t("schedule.visit.close")}
            </Button>
          </div>
        </Show>
      </div>
    </DialogFrame>
  )
}

export function ScheduleVisitView(props: ViewProps) {
  return <ScheduleVisitScreen {...bridge.bindView(props, ScheduleVisitEmitter)} />
}

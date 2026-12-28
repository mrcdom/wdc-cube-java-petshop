// The schedule: the day's navigation, a day or a week, the filters, the mini calendar and the legends, the boarding
// strip, the columns (professionals on the day, days in the week) with the cards placed by their times; a card dragged
// to another column or time is dropped as the minute of the day (the presentation decides, and says why when the
// server refuses); the reminders' panel.
import { For, Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { ScheduleEmitter, type ScheduleState } from "@root/generated/contract/presenter/restricted/schedule/ScheduleScope"
import type { Card } from "@root/generated/contract/presenter/restricted/schedule/Card"
import type { Column } from "@root/generated/contract/presenter/restricted/schedule/Column"
import { Button, Icon, MenuButton, MiniCalendar, Segmented, Select } from "@root/components/ui"
import { formatMoney } from "@root/format"
import { t, tm } from "@root/i18n"
import { categoryLabel } from "../services/labels"
import { useAutoScroll, useDraggableVisit, useDropColumn } from "./dnd"
import {
  STATUSES,
  actionLabel,
  dayTimeLabel,
  longDateLabel,
  profileLabel,
  rangeLabel,
  shortDayLabel,
  statusClass,
  statusLabel,
  weekDays,
  weekLabel,
} from "./labels"
import "./schedule.css"

export type ScheduleEvents = Pick<
  ScheduleEmitter,
  | "onPickDate"
  | "onShift"
  | "onToday"
  | "onPickView"
  | "onPickProfessional"
  | "onPickKind"
  | "onNew"
  | "onRefresh"
  | "onToggleReminders"
  | "onOpen"
  | "onAdvance"
  | "onDrop"
  | "onDismissNotice"
>

/** The height of a minute in the grid, in px (15 minutes are 18 px). */
export const PX_PER_MIN = 1.2

/** All: the filters' first option. */
const ALL = "*"

/** "18 appointments · 2 canceled". */
export function summaryOf(s: ScheduleState): string {
  if (s.loading && !s.total) return t("schedule.loading")
  const main = t("schedule.visits", { count: String(s.total ?? 0) })
  return s.cancelled ? `${main} · ${t("schedule.cancelled", { count: String(s.cancelled) })}` : main
}

/** A column's caption: closed, its boarding (the week), its profile (the day), or its visits. */
export function captionOf(column: Column): string {
  if (column.closed) return t("schedule.closedTitle")
  if (column.guests) return t("schedule.guests", { count: String(column.guests) })
  if (column.profile) return profileLabel(column.profile)
  return t("schedule.visits", { count: String(column.cards?.length ?? 0) })
}

function VisitCard(props: { card: Card; dayStart: number; send: ScheduleEvents }): Element {
  const v = () => props.card
  const top = () => ((v().startMinute ?? 0) - props.dayStart) * PX_PER_MIN
  const height = () => Math.max(20, ((v().endMinute ?? 0) - (v().startMinute ?? 0)) * PX_PER_MIN - 2)
  const drag = useDraggableVisit(
    () => v().id ?? 0,
    () => !!v().movable,
  )
  const services = () => (v().serviceNames ?? []).join(" + ")
  return (
    <div
      ref={drag.attach}
      role="listitem"
      class={[
        "visit",
        `status-${statusClass(v().status)}`,
        v().movable && "visit-movable",
        drag.dragging() && "visit-dragging",
        height() < 44 && "visit-short",
        height() >= 44 && height() < 76 && "visit-compact",
        (v().lanes ?? 1) >= 3 && "visit-narrow",
      ]}
      style={{
        "--card": v().color ?? "#888888",
        top: `${top()}px`,
        height: `${height()}px`,
        left: `calc(${((v().lane ?? 0) / (v().lanes ?? 1)) * 100}% + 2px)`,
        width: `calc(${100 / (v().lanes ?? 1)}% - 4px)`,
      }}
      title={`${rangeLabel(v().start, v().end)} · ${v().petName} (${v().customerName})\n${services()} · ${v().professionalName}\n${statusLabel(v().status)} · ${formatMoney(v().price)}${v().notes ? `\n${v().notes}` : ""}`}
    >
      {/* named by what it shows (the time, the pet, the services, the status): WCAG 2.5.3 */}
      <button type="button" class="visit-open" onClick={() => props.send.onOpen(v().id ?? 0)}>
        <span class="visit-time">{(v().start ?? "").slice(11, 16)}</span>
        <strong class="visit-pet">{v().petName}</strong>
        <span class="visit-services">{services()}</span>
        <span class={["pill", `pill-${statusClass(v().status)}`]}>{statusLabel(v().status)}</span>
      </button>
      <Show when={(v().steps ?? []).length}>
        <MenuButton
          class="visit-menu"
          label="⋯"
          ariaLabel={t("schedule.card.status", { pet: v().petName ?? "" })}
          actions={(v().steps ?? []).map((step) => ({
            label: actionLabel(step),
            danger: step === "CANCELLED",
            onSelect: () => props.send.onAdvance(v().id ?? 0, step),
          }))}
        />
      </Show>
    </div>
  )
}

function ScheduleColumn(props: {
  column: Column
  dayStart: number
  height: number
  hours: number[]
  canDrop: boolean
  send: ScheduleEvents
}): Element {
  const c = () => props.column
  const drop = useDropColumn(
    () => props.canDrop && !c().closed,
    PX_PER_MIN,
    (visitId, minutesFromTop) => props.send.onDrop(visitId, c().id ?? "", Math.round(props.dayStart + minutesFromTop)),
  )
  return (
    <div
      ref={drop.attach}
      class={["agenda-col", c().today && "agenda-today", c().closed && "agenda-closed", drop.over() && "agenda-over"]}
      style={{ height: `${props.height}px` }}
      role="list"
      data-column={c().id}
      aria-label={`${c().title}: ${captionOf(c())}`}
    >
      <For each={props.hours}>
        {(minute) => <div class="agenda-line" style={{ top: `${(minute - props.dayStart) * PX_PER_MIN}px` }} />}
      </For>
      <For each={c().cards ?? []}>{(card) => <VisitCard card={card} dayStart={props.dayStart} send={props.send} />}</For>
    </div>
  )
}

export function ScheduleScreen(props: { scope: ScheduleState; send: ScheduleEvents }): Element {
  const s = props.scope
  const send = props.send
  const dayStart = () => s.dayStart ?? 8 * 60
  const dayEnd = () => s.dayEnd ?? 18 * 60
  const shownDate = () => s.date ?? s.today ?? ""
  const week = () => s.view === "week"
  const hours = () => {
    const list: number[] = []
    for (let m = Math.ceil(dayStart() / 60) * 60; m < dayEnd(); m += 60) list.push(m)
    return list
  }
  const height = () => (dayEnd() - dayStart()) * PX_PER_MIN
  const highlighted = () => (week() && shownDate() ? weekDays(shownDate()) : [])
  const autoScroll = useAutoScroll()
  const remindersLabel = () =>
    s.reminders?.length ? t("schedule.remindersCount", { count: String(s.reminders.length) }) : t("schedule.reminders")
  return (
    <div class="schedule">
      <header class="schedule-bar">
        <div class="row">
          <Button
            size="sm"
            icon="chevron-left"
            title={week() ? t("schedule.bar.prevWeek") : t("schedule.bar.prevDay")}
            onClick={() => send.onShift(-1)}
          />
          <Button size="sm" onClick={() => send.onToday()}>
            {t("schedule.bar.today")}
          </Button>
          <Button
            size="sm"
            icon="chevron-right"
            title={week() ? t("schedule.bar.nextWeek") : t("schedule.bar.nextDay")}
            onClick={() => send.onShift(1)}
          />
          <div class="schedule-title">
            <h1 class="page-title">{shownDate() ? (week() ? weekLabel(shownDate()) : longDateLabel(shownDate())) : ""}</h1>
            <span class="page-subtitle">{summaryOf(s)}</span>
          </div>
        </div>
        <div class="spacer" />
        <Segmented
          ariaLabel={t("schedule.bar.viewLabel")}
          options={[
            { value: "day", label: t("schedule.bar.day") },
            { value: "week", label: t("schedule.bar.weekView") },
          ]}
          value={s.view ?? "day"}
          onChange={(value) => send.onPickView(value)}
        />
        <Button onClick={() => send.onToggleReminders()}>{remindersLabel()}</Button>
        <Button icon="search" title={t("schedule.bar.refresh")} onClick={() => send.onRefresh()}>
          {t("schedule.bar.refresh")}
        </Button>
        <Show when={s.canCreate}>
          <Button variant="primary" onClick={() => send.onNew()}>
            {t("schedule.bar.newVisit")}
          </Button>
        </Show>
      </header>
      <Show when={s.notice}>
        <div class="notice schedule-notice" role="alert">
          <strong>{tm(s.noticeTitle)}</strong> {tm(s.notice)}
          <button type="button" class="icon-btn" aria-label={t("common.close")} onClick={() => send.onDismissNotice()}>
            <Icon name="close" size={14} />
          </button>
        </div>
      </Show>
      <div class="schedule-layout">
        <aside class="schedule-side">
          <MiniCalendar
            value={shownDate()}
            today={s.today}
            highlight={(iso) => highlighted().includes(iso)}
            onPick={(iso) => send.onPickDate(iso)}
          />
          <Show when={s.canFilterProfessional}>
            <Select
              label={t("schedule.side.professional")}
              options={[
                { value: ALL, label: t("schedule.allProfessionals") },
                ...(s.professionals ?? []).map((option) => ({
                  value: String(option.id),
                  label: `${option.name} · ${profileLabel(option.profile)}`,
                })),
              ]}
              value={s.professional ? String(s.professional) : ALL}
              onChange={(value) => send.onPickProfessional(value === ALL ? 0 : Number(value))}
            />
          </Show>
          <Select
            label={t("schedule.side.kind")}
            options={[
              { value: ALL, label: t("schedule.allKinds") },
              ...(s.kinds ?? []).map((kind) => ({ value: kind.id ?? "", label: categoryLabel(kind.id) })),
            ]}
            value={s.kind ?? ALL}
            onChange={(value) => send.onPickKind(value === ALL ? "" : value)}
          />
          <div>
            <div class="field-label">{t("schedule.side.kinds")}</div>
            <ul class="legend">
              <For each={s.kinds ?? []}>
                {(kind) => (
                  <li>
                    <i class="legend-swatch" style={{ background: kind.color }} />
                    {categoryLabel(kind.id)}
                  </li>
                )}
              </For>
            </ul>
          </div>
          <div>
            <div class="field-label">{t("schedule.side.statuses")}</div>
            <div class="legend-pills">
              <For each={STATUSES}>
                {(status) => <span class={["pill", `pill-${statusClass(status)}`]}>{statusLabel(status)}</span>}
              </For>
            </div>
          </div>
        </aside>
        <div class="schedule-main">
          <Show when={!week() && s.lodging?.length}>
            <div class="lodging" role="group" aria-label={t("schedule.lodging.aria")}>
              <span class="lodging-title">{t("schedule.lodging.title")}</span>
              <For each={s.lodging ?? []}>
                {(card) => (
                  <button
                    type="button"
                    class={["lodging-card", `status-${statusClass(card.status)}`]}
                    style={{ "--card": card.color ?? "#888888" }}
                    onClick={() => send.onOpen(card.id ?? 0)}
                  >
                    <strong>{card.petName}</strong> · {card.customerName}{" "}
                    <span class={["pill", `pill-${statusClass(card.status)}`]}>{statusLabel(card.status)}</span>
                  </button>
                )}
              </For>
            </div>
          </Show>
          <Show
            when={!s.error}
            fallback={
              <p class="form-error" role="alert">
                {tm(s.error?.message)}{" "}
                <Button size="sm" onClick={() => send.onRefresh()}>
                  {t("schedule.retry")}
                </Button>
              </p>
            }
          >
            <div
              ref={autoScroll}
              class={["agenda", week() && "agenda-week", s.loading && "agenda-loading"]}
              aria-busy={s.loading ? "true" : "false"}
              style={{ "--cols": String(Math.max(1, s.columns?.length ?? 0)) }}
            >
              <div class="agenda-head">
                <div class="agenda-gutter" />
                <For each={s.columns ?? []}>
                  {(column) => (
                    <div class={["agenda-col-head", column.today && "agenda-today", column.closed && "agenda-closed"]}>
                      <strong>{column.professionalId ? column.title : shortDayLabel(column.day ?? "")}</strong>
                      <span>{captionOf(column)}</span>
                    </div>
                  )}
                </For>
              </div>
              <div class="agenda-body">
                <div class="agenda-gutter agenda-hours" style={{ height: `${height()}px` }}>
                  <For each={hours()}>
                    {(minute) => (
                      <span class="agenda-hour" style={{ top: `${(minute - dayStart()) * PX_PER_MIN}px` }}>
                        {String(minute / 60).padStart(2, "0")}:00
                      </span>
                    )}
                  </For>
                </div>
                <For each={s.columns ?? []}>
                  {(column) => (
                    <ScheduleColumn
                      column={column}
                      dayStart={dayStart()}
                      height={height()}
                      hours={hours()}
                      canDrop={!!s.canCreate}
                      send={send}
                    />
                  )}
                </For>
                <Show when={!s.columns?.length && !s.loading}>
                  <div class="grid-empty">{t("schedule.noProfessionals")}</div>
                </Show>
              </div>
            </div>
          </Show>
        </div>
        <Show when={s.remindersOpen}>
          <aside class="reminders card" aria-label={t("schedule.reminders")}>
            <header class="card-header">
              <h2 class="card-title">{t("schedule.reminders")}</h2>
              <div class="spacer" />
              <button
                type="button"
                class="icon-btn"
                aria-label={t("schedule.remindersPanel.close")}
                onClick={() => send.onToggleReminders()}
              >
                <Icon name="close" size={16} />
              </button>
            </header>
            <p class="muted reminders-note">{t("schedule.remindersPanel.note")}</p>
            <Show when={s.reminders?.length} fallback={<p class="muted">{t("schedule.remindersPanel.empty")}</p>}>
              <ul class="reminders-list">
                <For each={s.reminders ?? []}>
                  {(card) => (
                    <li>
                      <button type="button" class="reminder" onClick={() => send.onOpen(card.id ?? 0)}>
                        <span class="reminder-when">{dayTimeLabel(card.start)}</span>
                        <strong>{card.petName}</strong>
                        <span class="muted">
                          {card.customerName} · {(card.serviceNames ?? []).join(" + ")}
                        </span>
                      </button>
                      <Show when={(card.steps ?? []).includes("CONFIRMED")}>
                        <Button size="sm" onClick={() => send.onAdvance(card.id ?? 0, "CONFIRMED")}>
                          {t("schedule.remindersPanel.confirm")}
                        </Button>
                      </Show>
                    </li>
                  )}
                </For>
              </ul>
            </Show>
          </aside>
        </Show>
      </div>
    </div>
  )
}

export function ScheduleView(props: ViewProps) {
  return <ScheduleScreen {...bridge.bindView(props, ScheduleEmitter)} />
}


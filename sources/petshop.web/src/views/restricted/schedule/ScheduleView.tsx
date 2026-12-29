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
  cardStatusClass,
  pillClass,
  statusLabel,
  weekLabel,
} from "./labels"
import { weekDays } from "@root/dates"
import Sel from "./schedule-sel"
import { ScheduleSpan } from "@root/generated/contract/presenter/restricted/schedule/ScheduleSpan"
import { IsoDate } from "@root/generated/contract/iso"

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
const ALL = "*" as const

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
    // an item of the column's list (role="list", which a <ul> cannot be)
    <div // NOSONAR typescript:S6819
      ref={drag.attach}
      role="listitem"
      class={[
        Sel.visit,
        cardStatusClass(v().status),
        v().movable && Sel.visitMovable,
        drag.dragging() && Sel.visitDragging,
        height() < 44 && Sel.visitShort,
        height() >= 44 && height() < 76 && Sel.visitCompact,
        (v().lanes ?? 1) >= 3 && Sel.visitNarrow,
      ]}
      style={{
        "--card": v().color ?? "#888888",
        top: `${top()}px`,
        height: `${height()}px`,
        left: `calc(${((v().lane ?? 0) / (v().lanes ?? 1)) * 100}% + 2px)`,
        width: `calc(${100 / (v().lanes ?? 1)}% - 4px)`,
      }}
      title={[
        `${rangeLabel(v().start, v().end)} · ${v().petName} (${v().customerName})`,
        `${services()} · ${v().professionalName}`,
        `${statusLabel(v().status)} · ${formatMoney(v().price)}`,
        ...(v().notes ? [v().notes] : []),
      ].join("\n")}
    >
      {/* named by what it shows (the time, the pet, the services, the status): WCAG 2.5.3 */}
      <button type="button" class={Sel.visitOpen} onClick={() => props.send.onOpen(v().id ?? 0)}>
        <span class={Sel.visitTime}>{(v().start ?? "").slice(11, 16)}</span>
        <strong class={Sel.visitPet}>{v().petName}</strong>
        <span class={Sel.visitServices}>{services()}</span>
        <span class={[Sel.pill, pillClass(v().status)]}>{statusLabel(v().status)}</span>
      </button>
      <Show when={(v().steps ?? []).length}>
        <MenuButton
          class={Sel.visitMenu}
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
    // a positioned column whose hour lines are drawn inside it: no <ul> could hold them, so the roles
    <div // NOSONAR typescript:S6819
      ref={drop.attach}
      class={[Sel.agendaCol, c().today && Sel.agendaToday, c().closed && Sel.agendaClosed, drop.over() && Sel.agendaOver]}
      style={{ height: `${props.height}px` }}
      role="list"
      data-column={c().id}
      aria-label={`${c().title}: ${captionOf(c())}`}
    >
      <For each={props.hours}>
        {(minute) => <div class={Sel.agendaLine} aria-hidden="true" style={{ top: `${(minute - props.dayStart) * PX_PER_MIN}px` }} />}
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
  const title = () => {
    if (!shownDate()) return ""
    return week() ? weekLabel(shownDate()) : longDateLabel(shownDate())
  }
  const week = () => s.view === ScheduleSpan.WEEK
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
    <div class={Sel.schedule}>
      <header class={Sel.bar}>
        <div class={[Sel.flexItemsCenter, Sel.gap8]}>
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
          <div class={Sel.title}>
            <h1 class={Sel.pageTitle}>{title()}</h1>
            <span class={Sel.pageSubtitle}>{summaryOf(s)}</span>
          </div>
        </div>
        <div class={Sel.flex1} />
        <Segmented
          ariaLabel={t("schedule.bar.viewLabel")}
          options={[
            { value: ScheduleSpan.DAY, label: t("schedule.bar.day") },
            { value: ScheduleSpan.WEEK, label: t("schedule.bar.weekView") },
          ]}
          value={s.view ?? ScheduleSpan.DAY}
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
        <div class={Sel.notice} role="alert">
          <strong>{tm(s.noticeTitle)}</strong> {tm(s.notice)}
          <button type="button" class={Sel.iconBtn} aria-label={t("common.close")} onClick={() => send.onDismissNotice()}>
            <Icon name="close" size={14} />
          </button>
        </div>
      </Show>
      <div class={Sel.layout}>
        <aside class={Sel.side}>
          <MiniCalendar
            value={shownDate()}
            today={s.today}
            highlight={(iso) => (highlighted() as string[]).includes(iso)}
            onPick={(iso) => send.onPickDate(IsoDate.of(iso))}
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
              ...(s.kinds ?? []).flatMap((kind) => (kind.id ? [{ value: kind.id, label: categoryLabel(kind.id) }] : [])),
            ]}
            value={s.kind ?? ALL}
            onChange={(value) => send.onPickKind(value === ALL ? null : value)}
          />
          <div>
            <div class={Sel.fieldLabel}>{t("schedule.side.kinds")}</div>
            <ul class={Sel.legend}>
              <For each={s.kinds ?? []}>
                {(kind) => (
                  <li>
                    <i class={Sel.legendSwatch} style={{ background: kind.color }} />
                    {categoryLabel(kind.id)}
                  </li>
                )}
              </For>
            </ul>
          </div>
          <div>
            <div class={Sel.fieldLabel}>{t("schedule.side.statuses")}</div>
            <div class={Sel.legendPills}>
              <For each={STATUSES}>
                {(status) => <span class={[Sel.pill, pillClass(status)]}>{statusLabel(status)}</span>}
              </For>
            </div>
          </div>
        </aside>
        <div class={Sel.main}>
          <Show when={!week() && s.lodging?.length}>
            <fieldset class={Sel.lodging} aria-label={t("schedule.lodging.aria")}>
              <span class={Sel.lodgingTitle}>{t("schedule.lodging.title")}</span>
              <For each={s.lodging ?? []}>
                {(card) => (
                  <button
                    type="button"
                    class={[Sel.lodgingCard, cardStatusClass(card.status)]}
                    style={{ "--card": card.color ?? "#888888" }}
                    onClick={() => send.onOpen(card.id ?? 0)}
                  >
                    <strong>{card.petName}</strong> · {card.customerName}{" "}
                    <span class={[Sel.pill, pillClass(card.status)]}>{statusLabel(card.status)}</span>
                  </button>
                )}
              </For>
            </fieldset>
          </Show>
          <Show
            when={!s.error}
            fallback={
              <p class={Sel.formError} role="alert">
                {tm(s.error?.message)}{" "}
                <Button size="sm" onClick={() => send.onRefresh()}>
                  {t("schedule.retry")}
                </Button>
              </p>
            }
          >
            <div
              ref={autoScroll}
              class={[Sel.agenda, week() && Sel.agendaWeek, s.loading && Sel.agendaLoading]}
              aria-busy={s.loading ? "true" : "false"}
              style={{ "--cols": String(Math.max(1, s.columns?.length ?? 0)) }}
            >
              <div class={Sel.agendaHead}>
                <div class={Sel.agendaGutter} />
                <For each={s.columns ?? []}>
                  {(column) => (
                    <div class={[Sel.agendaColHead, column.today && Sel.agendaToday, column.closed && Sel.agendaClosed]}>
                      <strong>{column.professionalId ? column.title : shortDayLabel(column.day ?? "")}</strong>
                      <span>{captionOf(column)}</span>
                    </div>
                  )}
                </For>
              </div>
              <div class={Sel.agendaBody}>
                <div class={[Sel.agendaGutter, Sel.agendaHours]} style={{ height: `${height()}px` }}>
                  <For each={hours()}>
                    {(minute) => (
                      <span class={Sel.agendaHour} style={{ top: `${(minute - dayStart()) * PX_PER_MIN}px` }}>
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
                  <div class={Sel.gridEmpty}>{t("schedule.noProfessionals")}</div>
                </Show>
              </div>
            </div>
          </Show>
        </div>
        <Show when={s.remindersOpen}>
          <aside class={[Sel.reminders, Sel.card]} aria-label={t("schedule.reminders")}>
            <header class={Sel.cardHeader}>
              <h2 class={Sel.cardTitle}>{t("schedule.reminders")}</h2>
              <div class={Sel.flex1} />
              <button
                type="button"
                class={Sel.iconBtn}
                aria-label={t("schedule.remindersPanel.close")}
                onClick={() => send.onToggleReminders()}
              >
                <Icon name="close" size={16} />
              </button>
            </header>
            <p class={[Sel.textSecondary, Sel.remindersNote]}>{t("schedule.remindersPanel.note")}</p>
            <Show when={s.reminders?.length} fallback={<p class={Sel.textSecondary}>{t("schedule.remindersPanel.empty")}</p>}>
              <ul class={Sel.remindersList}>
                <For each={s.reminders ?? []}>
                  {(card) => (
                    <li>
                      <button type="button" class={Sel.reminder} onClick={() => send.onOpen(card.id ?? 0)}>
                        <span class={Sel.reminderWhen}>{dayTimeLabel(card.start)}</span>
                        <strong>{card.petName}</strong>
                        <span class={Sel.textSecondary}>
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


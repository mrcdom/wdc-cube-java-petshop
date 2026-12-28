// What the dashboard's cards share: the frame (the title and the actions that arrange the stack), the link to a card's
// section, and the progress ring of the goal (an SVG of its own).
import type { JSX } from "@solidjs/web"
import { type Element } from "solid-js"
import { Button, Icon } from "@root/components/ui"
import { type MessageKey, segmentOf, t } from "@root/i18n"
import Sel from "./dashboard-sel"
import { DashboardCardKind } from "@root/generated/contract/presenter/restricted/dashboard/DashboardCardKind"

/** A card's name: "Today's schedule", … */
export const cardLabel = (id: DashboardCardKind) => t(`dashboard.cards.${segmentOf(id)}` as MessageKey)

/** The frame's state, which every card's scope has. */
export type CardFrame = { first?: boolean; last?: boolean; loading?: boolean }

/** The frame's events. */
export type FrameEvents = { onMoveUp: () => void; onMoveDown: () => void; onRemove: () => void }

export function Frame(props: {
  id: DashboardCardKind
  card: CardFrame
  send: FrameEvents
  class?: JSX.ClassValue
  action?: Element
  children?: Element
}): Element {
  const title = () => cardLabel(props.id)
  return (
    <section
      class={[Sel.card, Sel.dashboardCard, props.class, props.card.loading && Sel.cardLoading]}
      aria-busy={props.card.loading ? "true" : "false"}
      data-card={segmentOf(props.id)}
    >
      <header class={Sel.cardHeader}>
        <h2 class={Sel.cardTitle}>{title()}</h2>
        <div class={Sel.flex1} />
        {props.action}
        <div class={Sel.tools}>
          <button
            type="button"
            class={Sel.iconBtn}
            aria-label={t("dashboard.moveUp", { title: title() })}
            disabled={props.card.first}
            onClick={() => props.send.onMoveUp()}
          >
            ↑
          </button>
          <button
            type="button"
            class={Sel.iconBtn}
            aria-label={t("dashboard.moveDown", { title: title() })}
            disabled={props.card.last}
            onClick={() => props.send.onMoveDown()}
          >
            ↓
          </button>
          <button type="button" class={Sel.iconBtn} aria-label={t("dashboard.remove", { title: title() })} onClick={() => props.send.onRemove()}>
            <Icon name="close" size={14} />
          </button>
        </div>
      </header>
      {props.children}
    </section>
  )
}

export const linkAction = (label: string, run: () => void) => (
  <Button size="sm" variant="ghost" onClick={run}>
    {label}
  </Button>
)

/** The progress ring. */
export function Ring(props: { ratio: number; label: string }): Element {
  const r = 52
  const length = 2 * Math.PI * r
  const shown = () => Math.min(1, Math.max(0, props.ratio))
  return (
    <svg class={Sel.ring} viewBox="0 0 128 128" role="img" aria-label={props.label}>
      <circle cx="64" cy="64" r={r} class={Sel.ringTrack} />
      <circle
        cx="64"
        cy="64"
        r={r}
        class={[Sel.ringFill, props.ratio >= 1 && Sel.ringDone]}
        stroke-dasharray={`${length * shown()} ${length}`}
        transform="rotate(-90 64 64)"
      />
      <text x="64" y="70" text-anchor="middle" class={Sel.ringText}>
        {Math.round(props.ratio * 100)}%
      </text>
    </svg>
  )
}

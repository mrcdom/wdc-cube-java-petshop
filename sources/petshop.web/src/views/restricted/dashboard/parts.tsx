// What the dashboard's cards share: the frame (the title and the actions that arrange the stack), the link to a card's
// section, and the progress ring of the goal (an SVG of its own).
import { type Element } from "solid-js"
import { Button, Icon } from "@root/components/ui"
import { t, type MessageKey } from "@root/i18n"

/** A card's name: "Today's schedule", … */
export const cardLabel = (id: string) => t(`dashboard.cards.${id}` as MessageKey)

/** The frame's state, which every card's scope has. */
export type CardFrame = { first?: boolean; last?: boolean; loading?: boolean }

/** The frame's events. */
export type FrameEvents = { onMoveUp: () => void; onMoveDown: () => void; onRemove: () => void }

export function Frame(props: {
  id: string
  card: CardFrame
  send: FrameEvents
  class?: string
  action?: Element
  children?: Element
}): Element {
  const title = () => cardLabel(props.id)
  return (
    <section
      class={["card", "dash-card", props.class, props.card.loading && "dash-loading"]}
      aria-busy={props.card.loading ? "true" : "false"}
      data-card={props.id}
    >
      <header class="card-header">
        <h2 class="card-title">{title()}</h2>
        <div class="spacer" />
        {props.action}
        <div class="dash-tools">
          <button
            type="button"
            class="icon-btn"
            aria-label={t("dashboard.moveUp", { title: title() })}
            disabled={props.card.first}
            onClick={() => props.send.onMoveUp()}
          >
            ↑
          </button>
          <button
            type="button"
            class="icon-btn"
            aria-label={t("dashboard.moveDown", { title: title() })}
            disabled={props.card.last}
            onClick={() => props.send.onMoveDown()}
          >
            ↓
          </button>
          <button type="button" class="icon-btn" aria-label={t("dashboard.remove", { title: title() })} onClick={() => props.send.onRemove()}>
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
    <svg class="ring" viewBox="0 0 128 128" role="img" aria-label={props.label}>
      <circle cx="64" cy="64" r={r} class="ring-track" />
      <circle
        cx="64"
        cy="64"
        r={r}
        class={["ring-fill", props.ratio >= 1 && "ring-done"]}
        stroke-dasharray={`${length * shown()} ${length}`}
        transform="rotate(-90 64 64)"
      />
      <text x="64" y="70" text-anchor="middle" class="ring-text">
        {Math.round(props.ratio * 100)}%
      </text>
    </svg>
  )
}

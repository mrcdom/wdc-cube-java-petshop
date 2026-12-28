// The dashboard: the period picker and the stack of cards the reader arranges (↑ ↓ ✕), each card a view of its own;
// the cards out of the stack in the "Add card" menu.
import { For, Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { DashboardEmitter, type DashboardState } from "@root/generated/contract/presenter/restricted/dashboard/DashboardScope"
import { Button, MenuButton, PageHeader } from "@root/components/ui"
import { formatDate } from "@root/format"
import { t, tm } from "@root/i18n"
import { type Draw, drawView } from "../../draw"
import { cardLabel } from "./parts"
import "./dashboard.css"

export type DashboardEvents = Pick<DashboardEmitter, "onAddCard" | "onResetCards" | "onRetry">

export function DashboardScreen(props: { scope: DashboardState; send: DashboardEvents; draw: Draw }): Element {
  const s = props.scope
  const send = props.send
  return (
    <div class="dashboard">
      <PageHeader
        title={t("dashboard.title")}
        subtitle={s.date ? t("dashboard.subtitle", { date: formatDate(s.date) }) : t("dashboard.loading")}
        actions={
          <>
            <Show when={s.hidden?.length}>
              <MenuButton
                label={t("dashboard.addCard")}
                actions={(s.hidden ?? []).map((id) => ({ label: cardLabel(id), onSelect: () => send.onAddCard(id) }))}
              />
            </Show>
            <Show when={!s.isDefault}>
              <Button size="sm" variant="ghost" onClick={() => send.onResetCards()}>
                {t("dashboard.resetCards")}
              </Button>
            </Show>
          </>
        }
      >
        <div class="dashboard-period">{props.draw(s.periodPickerViewId)}</div>
      </PageHeader>
      <Show when={s.error}>
        <p class="form-error" role="alert">
          {tm(s.error?.message)}{" "}
          <Button size="sm" onClick={() => send.onRetry()}>
            {t("dashboard.retry")}
          </Button>
        </p>
      </Show>
      <div class="dash-cards">
        <For each={s.cardsViewIds ?? []}>{(vsid) => props.draw(vsid)}</For>
      </div>
      <Show when={!s.cardsViewIds?.length}>
        <p class="muted">{t("dashboard.empty")}</p>
      </Show>
    </div>
  )
}

export function DashboardView(props: ViewProps) {
  return <DashboardScreen {...bridge.bindView(props, DashboardEmitter)} draw={drawView} />
}

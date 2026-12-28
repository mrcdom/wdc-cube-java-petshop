// A customer's record: the header (the initials, the situation, the offers, a debt), the way back, the deletion for
// who may, and the tabs, whose body is the tab's own view.
import { Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  CustomerDetailEmitter,
  type CustomerDetailState,
} from "@root/generated/contract/presenter/restricted/customers/detail/CustomerDetailScope"
import { Badge, Button, TabBar } from "@root/components/ui"
import { formatCpf, formatDate, formatMoney, formatPhone } from "@root/format"
import { type MessageKey, segmentOf, t, tm } from "@root/i18n"
import { type Draw, drawView } from "../../draw"
import { SITUATION_TONES, initials, situationLabel } from "./labels"
import Sel from "./customers-sel"
import { CustomerDetailTab } from "@root/generated/contract/presenter/restricted/customers/detail/CustomerDetailTab"

export type CustomerDetailEvents = Pick<CustomerDetailEmitter, "onSelectTab" | "onBack" | "onDelete" | "onRetry">

/** The tabs, in the bar's order. */
const TABS = Object.values(CustomerDetailTab)

export function CustomerDetailScreen(props: {
  scope: CustomerDetailState
  send: CustomerDetailEvents
  draw: Draw
}): Element {
  const s = props.scope
  const send = props.send
  const card = () => s.card
  const subtitle = () => {
    const c = card()
    if (!c) return ""
    return [
      formatCpf(c.cpf),
      formatPhone(c.phone),
      c.unitName && t("customers.detail.unit", { name: c.unitName }),
      c.createdAt && t("customers.detail.since", { date: formatDate(c.createdAt) }),
      c.email,
    ]
      .filter(Boolean)
      .join(" · ")
  }
  return (
    <div class={[Sel.flexCol, Sel.gap12]}>
      <Show when={!s.childViewId}>
      <header class={[Sel.card, Sel.head]}>
        <span class={Sel.avatar} aria-hidden="true">
          {initials(card()?.name)}
        </span>
        <div class={Sel.headText}>
          <div class={[Sel.flexItemsCenter, Sel.gap8]}>
            <h1 class={Sel.pageTitle}>{card()?.name ?? (s.loading ? t("customers.loading") : "")}</h1>
            <Show when={card()?.situation}>
              <Badge tone={SITUATION_TONES[card()?.situation ?? ""] ?? "neutral"}>{situationLabel(card()?.situation)}</Badge>
            </Show>
            <Show when={card()?.marketing}>
              <Badge tone="info">{t("customers.detail.acceptsOffers")}</Badge>
            </Show>
            <Show when={(card()?.balance ?? 0) < 0}>
              <Badge tone="danger">{t("customers.detail.balance", { amount: formatMoney(card()?.balance) })}</Badge>
            </Show>
          </div>
          <p class={Sel.pageSubtitle}>{subtitle()}</p>
        </div>
        <div class={Sel.pageActions}>
          <Button onClick={() => send.onBack()}>{t("customers.detail.back")}</Button>
          <Show when={s.canDelete && card()}>
            <Button variant="danger" onClick={() => send.onDelete()}>
              {t("customers.detail.delete")}
            </Button>
          </Show>
        </div>
      </header>
      </Show>
      <Show when={s.error}>
        <p class={Sel.formError} role="alert">
          {tm(s.error?.message)}{" "}
          <Show when={s.customer}>
            <Button size="sm" onClick={() => send.onRetry()}>
              {t("customers.retry")}
            </Button>
          </Show>
        </p>
      </Show>
      <Show when={s.customer && s.childViewId}>{props.draw(s.childViewId)}</Show>
      <Show when={s.customer && !s.childViewId}>
        <TabBar
          ariaLabel={t("customers.detail.tabsAria")}
          tabs={TABS.map((tab) => ({ value: tab, label: t(`customers.detail.tabs.${segmentOf(tab)}` as MessageKey) }))}
          value={s.tab ?? CustomerDetailTab.DATA}
          onChange={(tab) => send.onSelectTab(tab)}
        />
        {props.draw(s.tabBodyViewId)}
      </Show>
    </div>
  )
}

export function CustomerDetailView(props: ViewProps): Element {
  return <CustomerDetailScreen {...bridge.bindView(props, CustomerDetailEmitter)} draw={drawView} />
}

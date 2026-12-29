// The dashboard's cards: today's schedule (occupancy as a gauge, the next visits), the revenue (today and the period's
// bars), the month's goal (a ring), the campaigns on air (a banner that turns), the best sellers (a cloud), the stock's
// alerts.
import { For, Show, createSignal, onCleanup, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { ScheduleCardEmitter, type ScheduleCardState } from "@root/generated/contract/presenter/restricted/dashboard/ScheduleCardScope"
import { SalesCardEmitter, type SalesCardState } from "@root/generated/contract/presenter/restricted/dashboard/SalesCardScope"
import { GoalCardEmitter, type GoalCardState } from "@root/generated/contract/presenter/restricted/dashboard/GoalCardScope"
import { CampaignsCardEmitter, type CampaignsCardState } from "@root/generated/contract/presenter/restricted/dashboard/CampaignsCardScope"
import { ProductsCardEmitter, type ProductsCardState } from "@root/generated/contract/presenter/restricted/dashboard/ProductsCardScope"
import { AlertsCardEmitter, type AlertsCardState } from "@root/generated/contract/presenter/restricted/dashboard/AlertsCardScope"
import { Chart, cssVar, Icon, type ChartOption } from "@root/components/ui"
import { formatMoney, formatNumber } from "@root/format"
import { t } from "@root/i18n"
import { periodLabel } from "../../component/PeriodPickerView"
import { Frame, Ring, linkAction, type FrameEvents } from "./parts"
import Sel from "./dashboard-sel"
import ProductsSel from "@root/views/restricted/products/products-sel"
import { DashboardCardKind } from "@root/generated/contract/presenter/restricted/dashboard/DashboardCardKind"
import { Period } from "@root/generated/contract/component/periodpicker/Period"
import { dayMonth } from "@root/dates"


/** A next visit's time: the hour today, the day and the hour otherwise. */
export function whenOf(start: string | undefined, today: string | undefined): string {
  if (!start) return ""
  const hour = start.slice(11, 16)
  return start.startsWith(today ?? "-") ? hour : `${dayMonth(start)} ${hour}`
}

export type ScheduleCardEvents = Pick<ScheduleCardEmitter, keyof FrameEvents | "onOpenSchedule" | "onOpenVisit">

export function ScheduleCardScreen(props: { scope: ScheduleCardState; send: ScheduleCardEvents }): Element {
  const s = props.scope
  const percent = () => Math.round((s.occupancy ?? 0) * 100)
  const gauge = (): ChartOption => ({
    series: [
      {
        type: "gauge",
        startAngle: 200,
        endAngle: -20,
        min: 0,
        max: 100,
        radius: "100%",
        center: ["50%", "62%"],
        progress: { show: true, width: 14, itemStyle: { color: cssVar("--brand-600") } },
        axisLine: { lineStyle: { width: 14, color: [[1, cssVar("--surface-3")]] } },
        axisTick: { show: false },
        splitLine: { show: false },
        axisLabel: { show: false },
        pointer: { show: false },
        anchor: { show: false },
        title: { offsetCenter: [0, "30%"], fontSize: 12, color: cssVar("--ink-mute") },
        detail: { offsetCenter: [0, "-5%"], fontSize: 26, fontWeight: 700, color: cssVar("--brand-900"), formatter: "{value}%" },
        data: [{ value: percent(), name: t("dashboard.schedule.occupancy") }],
      },
    ],
  })
  return (
    <Frame id={DashboardCardKind.SCHEDULE} card={s} send={props.send} class={Sel.wide} action={linkAction(t("dashboard.schedule.open"), () => props.send.onOpenSchedule())}>
      <div class={Sel.agendaCard}>
        <div class={Sel.agendaCardGauge}>
          <Chart option={gauge()} height={150} ariaLabel={t("dashboard.schedule.occupancyAria", { percent: String(percent()) })} />
          <strong class={Sel.agendaCardTotal}>{t("dashboard.schedule.total", { count: String(s.total ?? 0) })}</strong>
          <span class={Sel.textSecondary}>
            {t("dashboard.schedule.status", {
              done: String(s.done ?? 0),
              inProgress: String(s.inProgress ?? 0),
              upcoming: String(s.upcoming ?? 0),
              cancelled: String(s.cancelled ?? 0),
            })}
          </span>
        </div>
        <div>
          <div class={Sel.fieldLabel}>{t("dashboard.schedule.next")}</div>
          <Show when={s.next?.length} fallback={<p class={Sel.textSecondary}>{t("dashboard.schedule.nothingMore")}</p>}>
            <ul class={Sel.nextList}>
              <For each={s.next ?? []}>
                {(visit) => (
                  <li>
                    <button type="button" class={Sel.nextItem} style={{ "--card": visit.color ?? "#888888" }} onClick={() => props.send.onOpenVisit(visit.id ?? 0)}>
                      <span class={Sel.nextWhen}>{whenOf(visit.start, s.today)}</span>
                      <span class={Sel.nextText}>
                        <span>
                          <strong>{visit.petName}</strong> · {visit.customerName}
                        </span>
                        <span class={Sel.textSecondary}>
                          {(visit.serviceNames ?? []).join(" + ")} · {visit.professionalName}
                        </span>
                      </span>
                    </button>
                  </li>
                )}
              </For>
            </ul>
          </Show>
        </div>
      </div>
    </Frame>
  )
}

export function ScheduleCardView(props: ViewProps) {
  return <ScheduleCardScreen {...bridge.bindView(props, ScheduleCardEmitter)} />
}

export type SalesCardEvents = Pick<SalesCardEmitter, keyof FrameEvents | "onOpenSales">

export function SalesCardScreen(props: { scope: SalesCardState; send: SalesCardEvents }): Element {
  const s = props.scope
  const total = () => formatMoney((s.daily ?? []).reduce((sum, day) => sum + (day.revenue ?? 0), 0))
  const period = () => periodLabel(s.period ?? Period.DAYS30)
  const option = (): ChartOption => ({
    grid: { left: 48, right: 8, top: 10, bottom: 24 },
    tooltip: {
      trigger: "axis",
      formatter: (params: { dataIndex: number }[]) => {
        const day = s.daily?.[params[0]!.dataIndex]
        return day
          ? t("dashboard.sales.hint", { label: dayMonth(day.date), money: formatMoney(day.revenue), count: String(day.count ?? 0) })
          : ""
      },
    },
    xAxis: { type: "category", data: (s.daily ?? []).map((day) => dayMonth(day.date)), axisTick: { show: false }, axisLabel: { color: cssVar("--ink-mute") } },
    yAxis: {
      type: "value",
      splitLine: { lineStyle: { color: cssVar("--line-soft") } },
      axisLabel: {
        color: cssVar("--ink-mute"),
        formatter: (value: number) =>
          value >= 1000 ? t("dashboard.sales.thousands", { value: formatNumber(Math.round(value / 1000)) }) : formatNumber(value),
      },
    },
    series: [
      {
        type: "bar",
        data: (s.daily ?? []).map((day) => (day.revenue ?? 0) / 100),
        itemStyle: { color: cssVar("--brand-600"), borderRadius: [3, 3, 0, 0] },
        barMaxWidth: 18,
      },
    ],
  })
  return (
    <Frame id={DashboardCardKind.SALES} card={s} send={props.send} class={Sel.wide} action={linkAction(t("dashboard.sales.open"), () => props.send.onOpenSales())}>
      <div class={[Sel.kpis, Sel.dashboardKpis]}>
        <div class={Sel.kpi}>
          <strong>{formatMoney(s.revenue)}</strong>
          <span>{t("dashboard.sales.today", { count: String(s.count ?? 0) })}</span>
        </div>
        <div class={Sel.kpi}>
          <strong>{formatMoney(s.ticket)}</strong>
          <span>{t("dashboard.sales.ticket")}</span>
        </div>
        <div class={Sel.kpi}>
          <strong>{total()}</strong>
          <span>{period()}</span>
        </div>
      </div>
      <Chart option={option()} height={200} ariaLabel={t("dashboard.sales.aria", { period: period(), total: total() })} />
    </Frame>
  )
}

export function SalesCardView(props: ViewProps) {
  return <SalesCardScreen {...bridge.bindView(props, SalesCardEmitter)} />
}

export type GoalCardEvents = Pick<GoalCardEmitter, keyof FrameEvents>

/** "68% of goal" or "Goal reached: 112%". */
export function ratioLabel(monthly: number, achieved: number): string {
  const percent = Math.round((monthly ? achieved / monthly : 0) * 100)
  return percent >= 100 ? t("dashboard.goal.reached", { percent: String(percent) }) : t("dashboard.goal.ofGoal", { percent: String(percent) })
}

export function GoalCardScreen(props: { scope: GoalCardState; send: GoalCardEvents }): Element {
  const s = props.scope
  const monthly = () => s.monthly ?? 0
  const achieved = () => s.achieved ?? 0
  const remaining = () => monthly() - achieved()
  return (
    <Frame id={DashboardCardKind.GOALS} card={s} send={props.send}>
      <div class={Sel.goal}>
        <Ring ratio={monthly() ? achieved() / monthly() : 0} label={ratioLabel(monthly(), achieved())} />
        <div class={[Sel.flexCol, Sel.gap12, Sel.goalText]}>
          <strong>{ratioLabel(monthly(), achieved())}</strong>
          <span>{t("dashboard.goal.achievedOf", { achieved: formatMoney(achieved()), monthly: formatMoney(monthly()) })}</span>
          <span class={Sel.textSecondary}>
            {remaining() > 0 ? t("dashboard.goal.remaining", { money: formatMoney(remaining()) }) : t("dashboard.goal.congrats")}
          </span>
        </div>
      </div>
    </Frame>
  )
}

export function GoalCardView(props: ViewProps) {
  return <GoalCardScreen {...bridge.bindView(props, GoalCardEmitter)} />
}

/** How long a banner stays before the next one. */
const BANNER_MS = 5000

export type CampaignsCardEvents = Pick<CampaignsCardEmitter, keyof FrameEvents | "onOpenCampaign">

export function CampaignsCardScreen(props: { scope: CampaignsCardState; send: CampaignsCardEvents }): Element {
  const s = props.scope
  const [index, setIndex] = createSignal(0)
  // the banners turn by themselves but for a reader who asks for less motion; they wait while the pointer is on them,
  // and stop when the focus enters or by the button, which alone turns them again (WCAG 2.2.2, the ARIA carousel)
  const [playing, setPlaying] = createSignal(!window.matchMedia?.("(prefers-reduced-motion: reduce)").matches)
  const [hovered, setHovered] = createSignal(false)
  const turning = () => playing() && !hovered()
  const banners = () => s.banners ?? []
  const current = () => (banners().length ? index() % banners().length : 0)
  let play: HTMLButtonElement | undefined
  const timer = setInterval(() => turning() && banners().length > 1 && setIndex((i) => (i + 1) % banners().length), BANNER_MS)
  onCleanup(() => clearInterval(timer))
  return (
    <Frame id={DashboardCardKind.CAMPAIGNS} card={s} send={props.send}>
      <Show when={banners().length} fallback={<p class={Sel.textSecondary}>{t("dashboard.campaigns.empty")}</p>}>
        <div
          class={Sel.carousel}
          onMouseEnter={() => setHovered(true)}
          onMouseLeave={() => setHovered(false)}
          onFocusIn={(event) => event.target !== play && setPlaying(false)}
          aria-roledescription={t("dashboard.campaigns.carousel")}
        >
          {/* the banner shown is announced only while they do not turn by themselves */}
          <div aria-live={turning() ? "off" : "polite"}>
            <For each={banners()}>
              {(banner, i) => (
                <button
                  type="button"
                  class={[Sel.carouselSlide, i() === current() && Sel.carouselOn]}
                  aria-hidden={i() === current() ? "false" : "true"}
                  tabindex={i() === current() ? 0 : -1}
                  onClick={() => props.send.onOpenCampaign(banner.id ?? 0)}
                >
                  <img src={bridge.downloadUrl(banner.picture) ?? ""} alt="" />
                  <span class={Sel.carouselTitle}>{banner.title}</span>
                </button>
              )}
            </For>
          </div>
          <div class={Sel.carouselDots}>
            <Show when={banners().length > 1}>
              <button
                ref={(el) => (play = el)}
                type="button"
                class={Sel.carouselPlay}
                aria-label={playing() ? t("dashboard.campaigns.pause") : t("dashboard.campaigns.play")}
                onClick={() => setPlaying(!playing())}
              >
                <Icon name={playing() ? "pause" : "play"} size={12} />
              </button>
            </Show>
            <For each={banners()}>
              {(banner, i) => (
                <button
                  type="button"
                  class={[Sel.carouselDot, i() === current() && Sel.carouselDotOn]}
                  aria-label={t("dashboard.campaigns.show", { title: banner.title ?? "" })}
                  aria-current={i() === current() ? "true" : undefined}
                  onClick={() => setIndex(i())}
                />
              )}
            </For>
          </div>
        </div>
      </Show>
    </Frame>
  )
}

export function CampaignsCardView(props: ViewProps) {
  return <CampaignsCardScreen {...bridge.bindView(props, CampaignsCardEmitter)} />
}

export type ProductsCardEvents = Pick<ProductsCardEmitter, keyof FrameEvents | "onOpenProduct">

export function ProductsCardScreen(props: { scope: ProductsCardState; send: ProductsCardEvents }): Element {
  const s = props.scope
  return (
    <Frame id={DashboardCardKind.PRODUCTS} card={s} send={props.send}>
      <Show when={s.products?.length} fallback={<p class={Sel.textSecondary}>{t("dashboard.products.empty")}</p>}>
        <div class={[ProductsSel.tagCloud, Sel.cloud]}>
          <For each={s.products ?? []}>
            {(product) => (
              <button
                type="button"
                class={ProductsSel.tag}
                style={{ "font-size": `${0.8 + (product.weight ?? 3) * 0.22}em` }}
                title={t("dashboard.products.hint", {
                  name: product.name ?? "",
                  quantity: String(product.quantity ?? 0),
                  money: formatMoney(product.revenue),
                })}
                onClick={() => props.send.onOpenProduct(product.id ?? 0)}
              >
                {product.shortName}
              </button>
            )}
          </For>
        </div>
      </Show>
    </Frame>
  )
}

export function ProductsCardView(props: ViewProps) {
  return <ProductsCardScreen {...bridge.bindView(props, ProductsCardEmitter)} />
}

export type AlertsCardEvents = Pick<AlertsCardEmitter, keyof FrameEvents | "onOpenStock">

export function AlertsCardScreen(props: { scope: AlertsCardState; send: AlertsCardEvents }): Element {
  const s = props.scope
  return (
    <Frame id={DashboardCardKind.ALERTS} card={s} send={props.send} action={linkAction(t("dashboard.alerts.open"), () => props.send.onOpenStock())}>
      <Show when={s.lowStock || s.expiring} fallback={<p class={Sel.ok}>{t("dashboard.alerts.ok")}</p>}>
        <ul class={Sel.alerts}>
          <li class={s.lowStock ? Sel.alertWarn : undefined}>{t("dashboard.alerts.lowStock", { count: String(s.lowStock ?? 0) })}</li>
          <li class={s.expiring ? Sel.alertDanger : undefined}>{t("dashboard.alerts.expiring", { count: String(s.expiring ?? 0) })}</li>
        </ul>
      </Show>
    </Frame>
  )
}

export function AlertsCardView(props: ViewProps) {
  return <AlertsCardScreen {...bridge.bindView(props, AlertsCardEmitter)} />
}

/** The CSS selectors of the dashboard module: its views take their classes from here, never from the scss. */
import { moduleSel } from "@root/global-sel"

import "./dashboard.scss"

const DashboardSel = moduleSel({
  agendaCard: "ps-dashboard__agenda-card",
  agendaCardGauge: "ps-dashboard__agenda-card-gauge",
  agendaCardTotal: "ps-dashboard__agenda-card-total",
  alertDanger: "ps-dashboard__alert--danger",
  alertWarn: "ps-dashboard__alert--warn",
  alerts: "ps-dashboard__alerts",
  dashboardCard: "ps-dashboard__card",
  cardLoading: "ps-dashboard__card--loading",
  cards: "ps-dashboard__cards",
  carousel: "ps-dashboard__carousel",
  carouselOn: "ps-dashboard__carousel--on",
  carouselDot: "ps-dashboard__carousel-dot",
  carouselDotOn: "ps-dashboard__carousel-dot--on",
  carouselDots: "ps-dashboard__carousel-dots",
  carouselPlay: "ps-dashboard__carousel-play",
  carouselSlide: "ps-dashboard__carousel-slide",
  carouselTitle: "ps-dashboard__carousel-title",
  cloud: "ps-dashboard__cloud",
  goal: "ps-dashboard__goal",
  goalText: "ps-dashboard__goal-text",
  dashboardKpis: "ps-dashboard__kpis",
  nextItem: "ps-dashboard__next-item",
  nextList: "ps-dashboard__next-list",
  nextText: "ps-dashboard__next-text",
  nextWhen: "ps-dashboard__next-when",
  ok: "ps-dashboard__ok",
  period: "ps-dashboard__period",
  ring: "ps-dashboard__ring",
  ringDone: "ps-dashboard__ring--done",
  ringFill: "ps-dashboard__ring-fill",
  ringText: "ps-dashboard__ring-text",
  ringTrack: "ps-dashboard__ring-track",
  tools: "ps-dashboard__tools",
  wide: "ps-dashboard__wide",
})

export default DashboardSel

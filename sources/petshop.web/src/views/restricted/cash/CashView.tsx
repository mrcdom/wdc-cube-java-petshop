// The cash register of the unit: the day chosen (today by default), its steps (open, receive, close), the drawer's
// amounts, what each method brought in, the withdrawals and top-ups, and the last 30 days.
import { For, Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { CashEmitter, type CashState } from "@root/generated/contract/presenter/restricted/cash/CashScope"
import type { HistoryLine } from "@root/generated/contract/presenter/restricted/cash/HistoryLine"
import type { MovementLine } from "@root/generated/contract/presenter/restricted/cash/MovementLine"
import type { RegisterStatus } from "@root/generated/contract/presenter/restricted/cash/RegisterStatus"
import { Badge, Button, Card, DataGrid, DateField, PageHeader, TextField, type GridColumn, type Tone } from "@root/components/ui"
import { formatDateTime, formatMoney } from "@root/format"
import { t, tm, type MessageKey } from "@root/i18n"
import { methodLabel } from "../sales/labels"
import { dayLabel, differenceClass, differenceLabel } from "./labels"
import Sel from "./cash-sel"
import { isoOf } from "@root/dates"
import { IsoDate } from "@root/generated/contract/iso"

export type CashEvents = Pick<
  CashEmitter,
  "onSelectDate" | "onToday" | "openingText" | "onOpenRegister" | "onMovement" | "onCloseRegister" | "onRetry"
>

const STEPS = ["open", "receive", "close"] as const

/** The step of the day each status is at, and its badge's tone. */
const STEP_OF: Record<RegisterStatus, number> = { NO_REGISTER: 0, OPEN: 1, CLOSED: 2 }
const TONE_OF: Record<RegisterStatus, Tone> = { NO_REGISTER: "warn", OPEN: "ok", CLOSED: "neutral" }


const movementColumns = (): GridColumn<MovementLine>[] => [
  { id: "at", header: t("cash.col.time"), width: "80px", cell: (m) => formatDateTime(m.at).slice(-5) },
  {
    id: "kind",
    header: t("cash.col.kind"),
    width: "110px",
    cell: (m) => (m.kind === "WITHDRAWAL" ? t("cash.movement.withdrawal") : t("cash.movement.topUp")),
  },
  { id: "note", header: t("cash.col.note"), width: "minmax(160px, 2fr)", cell: (m) => <span>{m.note || "—"}</span> },
  {
    id: "amount",
    header: t("cash.col.amount"),
    align: "right",
    width: "120px",
    cell: (m) => (
      <strong class={(m.amount ?? 0) < 0 ? Sel.amountMinus : Sel.amountPlus}>
        {`${(m.amount ?? 0) < 0 ? "−" : "+"} ${formatMoney(Math.abs(m.amount ?? 0))}`}
      </strong>
    ),
  },
]

const historyColumns = (): GridColumn<HistoryLine>[] => [
  { id: "date", header: t("cash.col.day"), width: "140px", cell: (h) => dayLabel(h.date) },
  {
    id: "status",
    header: t("cash.col.status"),
    width: "100px",
    cell: (h) => <Badge tone={h.open ? "warn" : "ok"}>{h.open ? t("cash.open") : t("cash.closed")}</Badge>,
  },
  { id: "sales", header: t("cash.col.sales"), align: "right", width: "80px", cell: (h) => h.saleCount },
  { id: "opening", header: t("cash.col.opening"), align: "right", width: "110px", cell: (h) => formatMoney(h.opening) },
  { id: "expected", header: t("cash.col.expected"), align: "right", width: "110px", cell: (h) => formatMoney(h.expected) },
  {
    id: "closing",
    header: t("cash.col.counted"),
    align: "right",
    width: "110px",
    cell: (h) => (h.closing === null || h.closing === undefined ? "—" : formatMoney(h.closing)),
  },
  {
    id: "difference",
    header: t("cash.col.difference"),
    align: "right",
    width: "130px",
    cell: (h) => <strong class={differenceClass(h.difference)}>{h.difference === null || h.difference === undefined ? "—" : differenceLabel(h.difference)}</strong>,
  },
]

export function CashScreen(props: { scope: CashState; send: CashEvents }): Element {
  const s = props.scope
  const send = props.send
  const isToday = () => !!s.day && s.day === s.today
  const stepIndex = () => STEP_OF[s.status ?? "NO_REGISTER"]
  const canMove = () => !!s.canOperate && isToday() && s.status === "OPEN"
  const canOpen = () => !!s.canOperate && isToday() && s.status === "NO_REGISTER" && !s.loading && !s.error
  const statusLabel = () => {
    if (s.status === "OPEN") return t("cash.status.open")
    if (s.status === "CLOSED") return t("cash.status.closed")
    return isToday() ? t("cash.status.notOpenToday") : t("cash.status.noneThisDay")
  }
  const statusTone = (): Tone => TONE_OF[s.status ?? "NO_REGISTER"]
  const received = () => (s.methods ?? []).reduce((sum, line) => sum + (line.amount ?? 0), 0)
  return (
    <div class={Sel.cash}>
      <PageHeader
        title={t("sections.cash")}
        subtitle={isToday() ? t("cash.today", { day: dayLabel(s.day) }) : dayLabel(s.day)}
        actions={
          <>
            <Button disabled={!canMove()} onClick={() => send.onMovement()}>
              {t("cash.movementButton")}
            </Button>
            <Button variant="primary" disabled={!canMove()} onClick={() => send.onCloseRegister()}>
              {t("cash.closeRegister")}
            </Button>
          </>
        }
      />
      <div class={Sel.toolbar}>
        <DateField
          label={t("cash.day")}
          value={s.day ?? ""}
          max={s.today}
          onChange={(date) => (date ? send.onSelectDate(isoOf(date)) : send.onToday())}
        />
        <Button disabled={isToday()} onClick={() => send.onToday()}>
          {t("cash.todayButton")}
        </Button>
        <span class={Sel.toolbarNote}>
          <Badge tone={statusTone()}>{statusLabel()}</Badge>
        </span>
      </div>
      <Show when={s.error}>
        <p class={Sel.formError} role="alert">
          {tm(s.error?.message)}{" "}
          <Button size="sm" onClick={() => send.onRetry()}>
            {t("cash.retry")}
          </Button>
        </p>
      </Show>
      <div class={[Sel.layout, s.loading && Sel.layoutLoading]} aria-busy={s.loading ? "true" : "false"}>
        <Card title={t("cash.daySteps")}>
          <ol class={Sel.vsteps}>
            <For each={STEPS}>
              {(step, index) => (
                <li
                  class={[Sel.vstep, index() < stepIndex() && Sel.vstepDone, index() === stepIndex() && Sel.vstepCurrent]}
                  aria-current={index() === stepIndex() ? "step" : undefined}
                >
                  <span class={Sel.vstepMark}>{index() < stepIndex() ? "✓" : index() + 1}</span>
                  <div class={Sel.vstepText}>
                    <strong>{t(`cash.steps.${step}Caption` as MessageKey)}</strong>
                    <Show when={index() === stepIndex()}>
                      <span class={Sel.textSecondary}>{t(`cash.steps.${step}Text` as MessageKey)}</span>
                    </Show>
                  </div>
                </li>
              )}
            </For>
          </ol>
          <Show when={canOpen()}>
            <div class={[Sel.flexCol, Sel.gap12, Sel.open]}>
              <TextField
                label={t("cash.openingValue")}
                value={s.openingText ?? ""}
                onInput={(value) => send.openingText(value)}
                error={s.openError ? tm(s.openError) : undefined}
                onEnter={() => send.onOpenRegister()}
              />
              <Button variant="primary" onClick={() => send.onOpenRegister()}>
                {t("cash.openRegister")}
              </Button>
            </div>
          </Show>
        </Card>
        <div class={[Sel.flexCol, Sel.gap12]}>
          <div class={Sel.boards}>
            <Card title={t("cash.drawer")}>
              <dl class={Sel.valueList}>
                <dt>{t("cash.openingChange")}</dt>
                <dd>{formatMoney(s.opening)}</dd>
                <dt>{t("cash.cashSales")}</dt>
                <dd>{formatMoney(s.cashSales)}</dd>
                <dt>{t("cash.supplies")}</dt>
                <dd>{formatMoney(s.topUps)}</dd>
                <dt>{t("cash.withdrawals")}</dt>
                <dd class={s.withdrawals ? Sel.amountMinus : undefined}>
                  {s.withdrawals ? `− ${formatMoney(s.withdrawals)}` : formatMoney(0)}
                </dd>
                <dt class={Sel.valueStrong}>{t("cash.expected")}</dt>
                <dd class={Sel.valueStrong}>{formatMoney(s.expected)}</dd>
                <dt>{t("cash.countedAtClosing")}</dt>
                <dd>{s.closing === null || s.closing === undefined ? "—" : formatMoney(s.closing)}</dd>
                <dt>{t("cash.difference")}</dt>
                <dd class={differenceClass(s.difference)}>
                  {s.difference === null || s.difference === undefined ? "—" : differenceLabel(s.difference)}
                </dd>
              </dl>
            </Card>
            <Card title={t("cash.byMethod")} actions={<span class={Sel.textSecondary}>{t("cash.sales", { count: String(s.saleCount ?? 0) })}</span>}>
              <dl class={Sel.valueList}>
                <For each={s.methods ?? []}>
                  {(line) => (
                    <>
                      <dt>{methodLabel(line.method)}</dt>
                      <dd>{formatMoney(line.amount)}</dd>
                    </>
                  )}
                </For>
                <dt class={Sel.valueStrong}>{t("cash.total")}</dt>
                <dd class={Sel.valueStrong}>{formatMoney(received())}</dd>
              </dl>
            </Card>
          </div>
          <Card title={t("cash.movements")}>
            <DataGrid
              class={Sel.cashGrid}
              ariaLabel={t("cash.movements")}
              rowKey={(m) => m.key ?? ""}
              columns={movementColumns()}
              rows={s.movements ?? []}
              empty={t("cash.noMovements")}
            />
          </Card>
        </div>
      </div>
      <Card title={t("cash.last30")}>
        <DataGrid
          class={Sel.history}
          ariaLabel={t("cash.last30")}
          rowKey={(h) => h.date ?? ""}
          columns={historyColumns()}
          rows={s.history ?? []}
          onRowClick={(row) => send.onSelectDate(IsoDate.of(row.date))}
          loading={s.loading}
          empty={t("cash.noHistory")}
        />
      </Card>
    </div>
  )
}

export function CashView(props: ViewProps): Element {
  return <CashScreen {...bridge.bindView(props, CashEmitter)} />
}

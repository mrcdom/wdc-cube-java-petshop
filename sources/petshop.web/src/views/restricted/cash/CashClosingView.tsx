// The closing of today's register, in a dialog, in steps: the count of bills and coins, the check against the expected,
// the discrepancy (acknowledged when there is one) and the confirmation (forced when the day has draft sales).
import { For, Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  CashClosingEmitter,
  type CashClosingState,
} from "@root/generated/contract/presenter/restricted/cash/closing/CashClosingScope"
import { Button, Checkbox, DialogFrame } from "@root/components/ui"
import { formatMoney } from "@root/format"
import { LANGUAGE, t, tm } from "@root/i18n"
import { methodLabel } from "../sales/labels"
import { differenceClass, differenceLabel } from "./labels"
import "./cash.css"

export type CashClosingEvents = Pick<
  CashClosingEmitter,
  "onGoStep" | "onCount" | "onAcknowledge" | "onForce" | "onClear" | "onConfirm" | "onClose"
>

/** How many steps there are. */
export const STEPS = 4

/** A bill or a coin: "R$ 200", "R$ 0.50". */
export function denominationLabel(cents: number): string {
  const digits = cents % 100 ? 2 : 0
  return new Intl.NumberFormat(LANGUAGE, {
    style: "currency",
    currency: "BRL",
    currencyDisplay: "narrowSymbol",
    minimumFractionDigits: digits,
    maximumFractionDigits: digits,
  })
    .format(cents / 100)
    .replace(/ /g, " ")
}

export function CashClosingScreen(props: { scope: CashClosingState; send: CashClosingEvents }): Element {
  const s = props.scope
  const send = props.send
  const step = () => s.step ?? 1
  const difference = () => s.difference ?? 0
  const captions = () => [
    t("cash.closing.stepCount"),
    t("cash.closing.stepCheck"),
    t("cash.closing.stepDifference"),
    t("cash.closing.stepConfirm"),
  ]
  const differenceText = () =>
    difference() === 0
      ? t("cash.closing.matches")
      : difference() < 0
        ? t("cash.closing.missing", { amount: formatMoney(-difference()) })
        : t("cash.closing.surplus", { amount: formatMoney(difference()) })
  const checkLines = (): [string, string][] => [
    [t("cash.openingChange"), formatMoney(s.opening)],
    [t("cash.cashSales"), formatMoney(s.cashSales)],
    [t("cash.supplies"), formatMoney(s.topUps)],
    [t("cash.withdrawals"), s.withdrawals ? `− ${formatMoney(s.withdrawals)}` : formatMoney(0)],
    [t("cash.closing.expectedDrawer"), formatMoney(s.expected)],
    [t("cash.closing.counted"), formatMoney(s.counted)],
  ]
  return (
    <DialogFrame title={t("cash.closing.title")} size="md" onClose={() => send.onClose()}>
      <div class="stack closing">
        <ol class="hsteps" aria-label={t("cash.closing.stepsLabel")}>
          <For each={captions()}>
            {(caption, index) => {
              const n = () => index() + 1
              return (
                <li class={["hstep", n() < step() && "hstep-done", n() === step() && "hstep-current"]}>
                  <button
                    type="button"
                    disabled={s.loading || n() > step()}
                    aria-current={n() === step() ? "step" : undefined}
                    onClick={() => send.onGoStep(n())}
                  >
                    <span class="hstep-mark">{n() < step() ? "✓" : n()}</span>
                    {caption}
                  </button>
                </li>
              )
            }}
          </For>
        </ol>
        <Show when={s.error}>
          <p class="form-error" role="alert">
            {tm(s.error)}
          </p>
        </Show>
        <Show when={s.loading}>
          <p class="muted">{t("cash.closing.loading")}</p>
        </Show>
        <Show when={!s.loading && !s.error}>
          <Show when={step() === 1}>
            <div class="closing-count">
              <For each={s.denominations ?? []}>
                {(cents, index) => (
                  <label class={["closing-coin", cents <= 100 && "closing-is-coin"]}>
                    <span class="closing-coin-label">{denominationLabel(cents)}</span>
                    <input
                      class="input"
                      type="number"
                      min={0}
                      step={1}
                      inputmode="numeric"
                      value={(s.counts ?? [])[index()] ?? 0}
                      onInput={(event) => send.onCount(index(), event.currentTarget.value)}
                    />
                    <span class="closing-sub">{formatMoney(cents * ((s.counts ?? [])[index()] ?? 0))}</span>
                  </label>
                )}
              </For>
            </div>
            <div class="row">
              <Button size="sm" variant="ghost" onClick={() => send.onClear()}>
                {t("cash.closing.clear")}
              </Button>
              <div class="spacer" />
              <span>
                {t("cash.closing.countedPrefix")} <strong>{formatMoney(s.counted)}</strong>
              </span>
            </div>
          </Show>
          <Show when={step() === 2}>
            <dl class="value-list">
              <For each={checkLines()}>
                {([label, value], index) => (
                  <>
                    <dt class={index() >= 4 ? "value-strong" : undefined}>{label}</dt>
                    <dd class={index() >= 4 ? "value-strong" : undefined}>{value}</dd>
                  </>
                )}
              </For>
            </dl>
            <Show when={(s.methods ?? []).length}>
              <details class="closing-methods">
                <summary>{t("cash.closing.otherMethods")}</summary>
                <dl class="value-list">
                  <For each={s.methods ?? []}>
                    {(line) => (
                      <>
                        <dt>{methodLabel(line.method)}</dt>
                        <dd>{formatMoney(line.amount)}</dd>
                      </>
                    )}
                  </For>
                </dl>
              </details>
            </Show>
          </Show>
          <Show when={step() === 3}>
            <div class={["closing-diff", difference() === 0 ? "closing-diff-ok" : "closing-diff-bad"]}>
              <strong>{differenceLabel(difference())}</strong>
              <span>{differenceText()}</span>
            </div>
            <Show when={difference() !== 0}>
              <Checkbox label={t("cash.closing.acknowledge")} checked={!!s.acknowledged} onChange={(value) => send.onAcknowledge(value)} />
            </Show>
          </Show>
          <Show when={step() === 4}>
            <dl class="value-list">
              <dt>{t("cash.expected")}</dt>
              <dd>{formatMoney(s.expected)}</dd>
              <dt>{t("cash.closing.counted")}</dt>
              <dd>{formatMoney(s.counted)}</dd>
              <dt class="value-strong">{t("cash.difference")}</dt>
              <dd class={["value-strong", differenceClass(difference())]}>{differenceLabel(difference())}</dd>
            </dl>
            <Show when={s.draftsWarning}>
              <p class="notice cash-warn" role="status">
                {tm(s.draftsWarning)}
              </p>
              <Checkbox label={t("cash.closing.force")} checked={!!s.force} onChange={(value) => send.onForce(value)} />
            </Show>
          </Show>
          <Show when={s.stepError}>
            <p class="form-error" role="alert">
              {tm(s.stepError)}
            </p>
          </Show>
        </Show>
        <div class="form-actions">
          <Button onClick={() => send.onClose()}>{t("common.cancel")}</Button>
          <Show when={step() > 1}>
            <Button onClick={() => send.onGoStep(step() - 1)}>{t("cash.closing.back")}</Button>
          </Show>
          <Show
            when={step() < STEPS}
            fallback={
              <Button variant="primary" disabled={!s.canConfirm} onClick={() => send.onConfirm()}>
                {t("cash.closeRegister")}
              </Button>
            }
          >
            <Button variant="primary" disabled={s.loading || !!s.error} onClick={() => send.onGoStep(step() + 1)}>
              {t("cash.closing.next")}
            </Button>
          </Show>
        </div>
      </div>
    </DialogFrame>
  )
}

export function CashClosingView(props: ViewProps): Element {
  return <CashClosingScreen {...bridge.bindView(props, CashClosingEmitter)} />
}

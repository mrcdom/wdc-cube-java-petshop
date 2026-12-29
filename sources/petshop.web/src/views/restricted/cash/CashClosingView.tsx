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
import Sel from "./cash-sel"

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
    // the no-break space Intl writes between the symbol and the number, a plain one on the denomination
    .replaceAll("\u00A0", " ")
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
  const differenceText = () => {
    if (difference() === 0) return t("cash.closing.matches")
    return difference() < 0
      ? t("cash.closing.missing", { amount: formatMoney(-difference()) })
      : t("cash.closing.surplus", { amount: formatMoney(difference()) })
  }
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
      <div class={[Sel.flexCol, Sel.gap12]}>
        <ol class={Sel.hsteps} aria-label={t("cash.closing.stepsLabel")}>
          <For each={captions()}>
            {(caption, index) => {
              const n = () => index() + 1
              return (
                <li class={[Sel.hstep, n() < step() && Sel.hstepDone, n() === step() && Sel.hstepCurrent]}>
                  <button
                    type="button"
                    disabled={s.loading || n() > step()}
                    aria-current={n() === step() ? "step" : undefined}
                    onClick={() => send.onGoStep(n())}
                  >
                    <span class={Sel.hstepMark}>{n() < step() ? "✓" : n()}</span>
                    {caption}
                  </button>
                </li>
              )
            }}
          </For>
        </ol>
        <Show when={s.error}>
          <p class={Sel.formError} role="alert">
            {tm(s.error)}
          </p>
        </Show>
        <Show when={s.loading}>
          <p class={Sel.textSecondary}>{t("cash.closing.loading")}</p>
        </Show>
        <Show when={!s.loading && !s.error}>
          <Show when={step() === 1}>
            <div class={Sel.closingCount}>
              <For each={s.denominations ?? []}>
                {(cents, index) => (
                  <label class={[Sel.closingCoin, cents <= 100 && Sel.closingIsCoin]}>
                    <span class={Sel.closingCoinLabel}>{denominationLabel(cents)}</span>
                    <input
                      class={Sel.input}
                      type="number"
                      min={0}
                      step={1}
                      inputmode="numeric"
                      value={(s.counts ?? [])[index()] ?? 0}
                      onInput={(event) => send.onCount(index(), event.currentTarget.value)}
                    />
                    <span class={Sel.closingSub}>{formatMoney(cents * ((s.counts ?? [])[index()] ?? 0))}</span>
                  </label>
                )}
              </For>
            </div>
            <div class={[Sel.flexItemsCenter, Sel.gap8]}>
              <Button size="sm" variant="ghost" onClick={() => send.onClear()}>
                {t("cash.closing.clear")}
              </Button>
              <div class={Sel.flex1} />
              <span>
                {t("cash.closing.countedPrefix")} <strong>{formatMoney(s.counted)}</strong>
              </span>
            </div>
          </Show>
          <Show when={step() === 2}>
            <dl class={Sel.valueList}>
              <For each={checkLines()}>
                {([label, value], index) => (
                  <>
                    <dt class={index() >= 4 ? Sel.valueStrong : undefined}>{label}</dt>
                    <dd class={index() >= 4 ? Sel.valueStrong : undefined}>{value}</dd>
                  </>
                )}
              </For>
            </dl>
            <Show when={(s.methods ?? []).length}>
              <details class={Sel.closingMethods}>
                <summary>{t("cash.closing.otherMethods")}</summary>
                <dl class={Sel.valueList}>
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
            <div class={[Sel.closingDiff, difference() === 0 ? Sel.closingDiffOk : Sel.closingDiffBad]}>
              <strong>{differenceLabel(difference())}</strong>
              <span>{differenceText()}</span>
            </div>
            <Show when={difference() !== 0}>
              <Checkbox label={t("cash.closing.acknowledge")} checked={!!s.acknowledged} onChange={(value) => send.onAcknowledge(value)} />
            </Show>
          </Show>
          <Show when={step() === 4}>
            <dl class={Sel.valueList}>
              <dt>{t("cash.expected")}</dt>
              <dd>{formatMoney(s.expected)}</dd>
              <dt>{t("cash.closing.counted")}</dt>
              <dd>{formatMoney(s.counted)}</dd>
              <dt class={Sel.valueStrong}>{t("cash.difference")}</dt>
              <dd class={[Sel.valueStrong, differenceClass(difference())]}>{differenceLabel(difference())}</dd>
            </dl>
            <Show when={s.draftsWarning}>
              <output class={[Sel.notice, Sel.warn]}>
                {tm(s.draftsWarning)}
              </output>
              <Checkbox label={t("cash.closing.force")} checked={!!s.force} onChange={(value) => send.onForce(value)} />
            </Show>
          </Show>
          <Show when={s.stepError}>
            <p class={Sel.formError} role="alert">
              {tm(s.stepError)}
            </p>
          </Show>
        </Show>
        <div class={Sel.formActions}>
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

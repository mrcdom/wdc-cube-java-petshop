// The record's Weight tab: the current weight, the curve (a chart), a new weighing, and the weighings.
import { Show, createEffect, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { PetWeightTabEmitter, type PetWeightTabState } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetWeightTabScope"
import type { WeightPoint } from "@root/generated/contract/presenter/restricted/petrecord/tabs/WeightPoint"
import { Button, Chart, DataGrid, DateField, Icon, TextField, cssVar, type ChartOption, type GridColumn } from "@root/components/ui"
import { formatDate, formatKg } from "@root/format"
import { LANGUAGE, t, tm } from "@root/i18n"
import Sel from "./pet-record-sel"

export type PetWeightTabEvents = Pick<PetWeightTabEmitter, "onSyncDate" | "onSyncKg" | "onAdd" | "onRemove">

/** A weighing, with its change from the one before (grams), for the grid. */
export type WeightRow = WeightPoint & { delta?: number }

/** The weighings, the latest first, each with its change from the one before. */
export function weightRows(points: readonly WeightPoint[]): WeightRow[] {
  return points
    .map((point, index) => ({ ...point, delta: index > 0 ? (point.grams ?? 0) - (points[index - 1]?.grams ?? 0) : undefined }))
    .reverse()
}

const isoOf = (date: Date) =>
  `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`

export function PetWeightTabScreen(props: { scope: PetWeightTabState; send: PetWeightTabEvents }): Element {
  const s = props.scope
  const send = props.send
  const points = () => s.points ?? []
  const [kg, setKg] = createSignal(s.newKg ?? "")
  createEffect(
    () => s.newKg ?? "",
    (next) => {
      setKg(next)
    },
  )
  const current = () => {
    const rows = weightRows(points())
    const last = rows[0]
    if (!last) return t("pets.weight.currentNone")
    return last.delta === undefined ? formatKg(last.grams) : `${formatKg(last.grams)} (${formatKg(last.delta, true)})`
  }
  const dayMonth = new Intl.DateTimeFormat(LANGUAGE, { day: "2-digit", month: "2-digit" })
  const number = new Intl.NumberFormat(LANGUAGE, { maximumFractionDigits: 3 })
  const option = (): ChartOption => ({
    grid: { left: 48, right: 24, top: 16, bottom: 32 },
    tooltip: { trigger: "axis", valueFormatter: (v: unknown) => t("pets.kg", { value: number.format(Number(v)) }) },
    xAxis: { type: "time", axisLabel: { formatter: (v: number) => dayMonth.format(v) } },
    yAxis: { type: "value", scale: true, axisLabel: { formatter: (v: number) => number.format(v) } },
    series: [
      {
        type: "line",
        name: t("pets.weight.series"),
        smooth: true,
        symbolSize: 8,
        color: cssVar("--brand-700") || "#13706a",
        areaStyle: { opacity: 0.12 },
        data: points().map((p) => [p.date, (p.grams ?? 0) / 1000]),
      },
    ],
  })
  const columns = (): GridColumn<WeightRow>[] => [
    { id: "date", header: t("pets.weight.columns.date"), width: "120px", cell: (p) => formatDate(p.date) },
    { id: "weight", header: t("pets.weight.columns.weight"), align: "right", width: "100px", cell: (p) => formatKg(p.grams) },
    {
      id: "delta",
      header: t("pets.weight.columns.delta"),
      align: "right",
      width: "100px",
      cell: (p) => (p.delta === undefined ? "" : formatKg(p.delta, true)),
    },
    {
      id: "remove",
      header: "",
      width: "48px",
      cell: (p) => (
        <Show when={!s.readOnly}>
          <button
            type="button"
            class={Sel.iconBtn}
            aria-label={t("pets.weight.remove", { date: formatDate(p.date) })}
            onClick={() => send.onRemove(p.date ?? "")}
          >
            <Icon name="trash" size={16} />
          </button>
        </Show>
      ),
    },
  ]
  return (
    <div class={[Sel.flexCol, Sel.gap12]}>
      <div>
        {t("pets.weight.current")}
        <strong>{current()}</strong>
      </div>
      <Show when={points().length > 0} fallback={<p class={Sel.textSecondary}>{t("pets.weight.none")}</p>}>
        <Chart option={option()} height={240} ariaLabel={t("pets.weight.chartAria")} />
      </Show>
      <div class={Sel.weightBottom}>
        <Show when={!s.readOnly}>
          <form
            class={[Sel.card, Sel.flexCol, Sel.gap12]}
            onSubmit={(event) => {
              event.preventDefault()
              send.onAdd()
            }}
          >
            <h3 class={Sel.cardTitle}>{t("pets.weight.newTitle")}</h3>
            <DateField
              label={t("pets.weight.date")}
              value={s.newDate ?? ""}
              onChange={(date) => send.onSyncDate(date ? isoOf(date) : "")}
              error={s.dateError ? tm(s.dateError) : undefined}
            />
            <TextField
              label={t("pets.weight.kg")}
              placeholder={t("pets.weight.kgPlaceholder")}
              value={kg()}
              onInput={(value) => {
                setKg(value)
                send.onSyncKg(value)
              }}
              error={s.kgError ? tm(s.kgError) : undefined}
            />
            <Show when={s.error}>
              <span class={Sel.fieldError}>{tm(s.error?.message)}</span>
            </Show>
            <Button type="submit" variant="primary" disabled={s.saving}>
              {s.saving ? t("pets.weight.registering") : t("pets.weight.register")}
            </Button>
          </form>
        </Show>
        <DataGrid
          ariaLabel={t("pets.weight.gridAria")}
          class={Sel.weightGrid}
          columns={columns()}
          rows={weightRows(points())}
          rowKey={(row) => row.date ?? ""}
          empty={t("pets.weight.empty")}
        />
      </div>
    </div>
  )
}

export function PetWeightTabView(props: ViewProps): Element {
  return <PetWeightTabScreen {...bridge.bindView(props, PetWeightTabEmitter)} />
}

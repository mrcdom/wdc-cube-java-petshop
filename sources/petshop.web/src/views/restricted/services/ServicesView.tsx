// The services' price table: a tab per category, the durations and the prices for each size edited cell by cell
// (double-click), the changes pending until saved, and the adjustment of the tab on show by a percentage.
import { Show, createEffect, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { ServicesEmitter, type ServicesState } from "@root/generated/contract/presenter/restricted/services/ServicesScope"
import type { Row } from "@root/generated/contract/presenter/restricted/services/Row"
import { Button, DataGrid, EditCell, PageHeader, TabBar, TextField, type GridColumn } from "@root/components/ui"
import { formatMoney } from "@root/format"
import { t, tm } from "@root/i18n"
import { categoryLabel, formatMinutes, sizeLabel, sizePriceLabel } from "./labels"
import Sel from "./services-sel"
import { AnimalSize } from "@root/generated/contract/br/com/wdc/petshop/api/pet/AnimalSize"

export type ServicesEvents = Pick<
  ServicesEmitter,
  "onCategory" | "onEditCell" | "onSyncAdjust" | "onAdjust" | "onSave" | "onDiscard" | "onNew" | "onRetry"
>

/** The tab of every category. */
const ALL = "*" as const

/** The sizes, when the scope has not said them yet. */
const SIZES = Object.values(AnimalSize)

/** An adjustment the presentation takes: -50% to 100%, not 0. */
export function adjustValid(text: string): boolean {
  const value = Number(text.trim().replace(",", "."))
  return text.trim() !== "" && Number.isFinite(value) && value !== 0 && value >= -50 && value <= 100
}

export function ServicesScreen(props: { scope: ServicesState; send: ServicesEvents }): Element {
  const s = props.scope
  const send = props.send
  const [adjust, setAdjust] = createSignal(s.adjust ?? "5")
  createEffect(
    () => s.adjust ?? "5",
    (value) => {
      setAdjust(value)
    },
  )
  const sizes = () => s.sizes ?? SIZES
  const pending = () => (s.pendingCount ?? 0) > 0
  const summary = () => {
    const total = t("services.count", { count: String((s.rows ?? []).length) })
    if (!pending()) return total
    return t("services.summaryPending", {
      total,
      changes: t("services.changes", { count: String(s.pendingCount ?? 0) }),
      services: t("services.count", { count: String(s.pendingServices ?? 0) }),
    })
  }
  // a cell: the value as the grid edits it (minutes, reais), sent as the presentation reads it
  const edit = (row: Row, field: string, label: string, display: string, value: number) => (
    <EditCell
      value={value}
      display={display}
      label={t("services.cellOf", { label, name: row.name ?? "" })}
      changed={(row.changed ?? []).includes(field)}
      formatOptions={field === "minutes" ? { maximumFractionDigits: 0 } : { minimumFractionDigits: 2, maximumFractionDigits: 2 }}
      onCommit={(typed) => send.onEditCell(row.id ?? 0, field, field === "minutes" ? String(Math.round(typed)) : typed.toFixed(2))}
    />
  )
  const columns = (): GridColumn<Row>[] => [
    {
      id: "name",
      header: t("services.colService"),
      width: "minmax(220px, 3fr)",
      cell: (r) => (
        <span class={Sel.name}>
          <i class={Sel.swatch} style={{ background: r.color ?? "transparent" }} aria-hidden="true" />
          {r.name}
        </span>
      ),
    },
    ...(s.category
      ? []
      : [{ id: "category", header: t("services.colCategory"), width: "minmax(120px, 1fr)", cell: (r: Row) => <span>{categoryLabel(r.category)}</span> }]),
    {
      id: "minutes",
      header: t("services.colMinutes"),
      align: "right",
      width: "110px",
      cell: (r) => edit(r, "minutes", t("services.colMinutes"), formatMinutes(r.minutes), r.minutes ?? 0),
    },
    ...sizes().map(
      (size, index): GridColumn<Row> => ({
        id: size,
        header: sizeLabel(size),
        align: "right",
        width: "120px",
        cell: (r) => edit(r, size, sizePriceLabel(size), formatMoney(r.prices?.[index]), (r.prices?.[index] ?? 0) / 100),
      }),
    ),
  ]
  const tabLabel = (category: string | undefined, count: number | undefined) =>
    t("services.tab", { name: category ? categoryLabel(category) : t("services.all"), count: String(count ?? 0) })
  return (
    <div class={Sel.pageFill}>
      <PageHeader
        title={t("services.title")}
        subtitle={summary()}
        actions={
          <>
            <Button disabled={!pending()} onClick={() => send.onDiscard()}>
              {t("services.discard")}
            </Button>
            <Button variant="primary" disabled={!pending()} onClick={() => send.onSave()}>
              {t("services.save")}
            </Button>
            <Button onClick={() => send.onNew()}>{t("services.newService")}</Button>
          </>
        }
      />
      <TabBar
        ariaLabel={t("services.categories")}
        tabs={(s.tabs ?? []).map((tab) => ({ value: tab.category ?? ALL, label: tabLabel(tab.category, tab.count) }))}
        value={s.category ?? ALL}
        onChange={(value) => send.onCategory(value === ALL ? null : value)}
      />
      <div class={[Sel.toolbar, Sel.servicesToolbar]}>
        <TextField
          class={Sel.adjust}
          label={t("services.adjust")}
          value={adjust()}
          onInput={(value) => {
            setAdjust(value)
            send.onSyncAdjust(value)
          }}
          onEnter={() => adjustValid(adjust()) && send.onAdjust()}
        />
        <Button disabled={!adjustValid(adjust()) || s.loading} onClick={() => send.onAdjust()}>
          {t("services.adjustApply")}
        </Button>
        <span class={Sel.toolbarNote}>{t("services.hint")}</span>
      </div>
      <Show when={s.notice}>
        <p class={Sel.notice} role="status">
          {tm(s.notice)}
        </p>
      </Show>
      <DataGrid
        ariaLabel={t("services.title")}
        rowKey={(row) => row.id ?? 0}
        columns={columns()}
        rows={s.rows ?? []}
        loading={s.loading}
        error={s.error ? tm(s.error.message) : undefined}
        onRetry={() => send.onRetry()}
        empty={t("services.empty")}
      />
    </div>
  )
}

export function ServicesView(props: ViewProps): Element {
  return <ServicesScreen {...bridge.bindView(props, ServicesEmitter)} />
}

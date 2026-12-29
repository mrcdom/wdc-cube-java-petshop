// An inventory count of a category, in a dialog: the category, its products with their stock a page at a time, the
// count typed in each (Enter or leaving sends it), the discrepancies and their balance over every page, and the
// adjustments applied.
import { Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { StockCountEmitter, type StockCountState } from "@root/generated/contract/presenter/restricted/stock/count/StockCountScope"
import type { CountRow } from "@root/generated/contract/presenter/restricted/stock/count/CountRow"
import { Button, DataGrid, DialogFrame, Pagination, Select, type GridColumn } from "@root/components/ui"
import { t, tm } from "@root/i18n"
import { quantity, signed } from "./labels"
import Sel from "./stock-sel"

export type StockCountEvents = Pick<StockCountEmitter, "onCategory" | "onCount" | "onFillExpected" | "onClear" | "onApply" | "onClose" | "onPage">

/** A product's count: empty clears it; a whole number of 0 or more is sent, anything else gives back the last one. */
export function CountInput(props: { row: CountRow; onCount: (value: string) => void }): Element {
  const counted = () => (props.row.counted === undefined || props.row.counted === null ? "" : String(props.row.counted))
  const commit = (input: HTMLInputElement) => {
    const text = input.value.trim()
    if (!text) {
      if (counted() !== "") props.onCount("")
      return
    }
    if (!/^\d{1,7}$/.test(text)) {
      input.value = counted()
      return
    }
    if (String(Number(text)) !== counted()) props.onCount(String(Number(text)))
  }
  return (
    <input
      class={[Sel.input, Sel.countInput]}
      type="number"
      min={0}
      step={1}
      inputmode="numeric"
      aria-label={t("stock.counting.countedOf", { name: props.row.productName ?? "" })}
      value={counted()}
      onChange={(event) => commit(event.currentTarget)}
      onKeyDown={(event: KeyboardEvent) => event.key === "Enter" && commit(event.currentTarget as HTMLInputElement)}
    />
  )
}

export function StockCountScreen(props: { scope: StockCountState; send: StockCountEvents }): Element {
  const s = props.scope
  const send = props.send
  const rows = () => s.rows ?? []
  const columns = (): GridColumn<CountRow>[] => [
    { id: "sku", header: t("stock.col.sku"), width: "100px", cell: (r) => r.sku },
    { id: "productName", header: t("stock.col.product"), width: "minmax(200px, 3fr)", cell: (r) => <span>{r.productName}</span> },
    { id: "categoryName", header: t("stock.col.category"), width: "minmax(120px, 1fr)", cell: (r) => <span>{r.categoryName}</span> },
    { id: "expected", header: t("stock.col.system"), align: "right", width: "90px", cell: (r) => quantity(r.expected) },
    {
      id: "counted",
      header: t("stock.col.counted"),
      align: "right",
      width: "110px",
      cell: (r) => <CountInput row={r} onCount={(value) => send.onCount(r.productId ?? 0, value)} />,
    },
    {
      id: "diff",
      header: t("stock.col.diff"),
      align: "right",
      width: "100px",
      cell: (r) =>
        r.diff === undefined || r.diff === null ? (
          ""
        ) : (
          <strong class={[!!r.diff && r.diff < 0 && Sel.statusOutOfStock, !!r.diff && r.diff > 0 && Sel.statusOk]}>{signed(r.diff)}</strong>
        ),
    },
  ]
  const summary = () => {
    if (!rows().length) return s.category === undefined || s.category === null ? t("stock.counting.chooseCategory") : t("stock.counting.empty")
    const parts = [
      t("stock.counting.counted", { counted: quantity(s.countedCount), total: quantity(s.total ?? rows().length) }),
      t("stock.counting.divergences", { count: String(s.divergentCount ?? 0) }),
    ]
    if (s.divergentCount) parts.push(t("stock.counting.balance", { value: signed(s.balance ?? 0) }))
    return parts.join(" · ")
  }
  return (
    <DialogFrame title={t("stock.count")} size="lg" onClose={() => send.onClose()}>
      <div class={[Sel.flexCol, Sel.gap12]}>
        <Show when={s.notice}>
          <output class={Sel.notice}>
            {tm(s.notice)}
          </output>
        </Show>
        <div class={[Sel.flexItemsCenter, Sel.gap8, Sel.countHead]}>
          <Select
            label={t("stock.counting.category")}
            placeholder={t("stock.counting.choose")}
            options={(s.categories ?? []).map((category) => ({
              value: String(category.id),
              label: `${category.path} (${quantity(category.count)})`,
            }))}
            value={s.category === undefined || s.category === null ? "" : String(s.category)}
            onChange={(value) => send.onCategory(Number(value))}
          />
          <span class={Sel.textSecondary}>{summary()}</span>
        </div>
        <Show when={s.category !== undefined && s.category !== null}>
          <DataGrid
            class={Sel.countGrid}
            ariaLabel={t("stock.counting.grid")}
            columns={columns()}
            rows={rows()}
            rowKey={(r) => r.productId ?? 0}
            loading={s.loading}
            empty={t("stock.counting.empty")}
            footer={<Pagination page={s.page ?? 1} pageSize={s.pageSize ?? 50} total={s.total ?? 0} onPage={(page) => send.onPage(page)} />}
          />
        </Show>
        <div class={Sel.formActions}>
          <Button variant="ghost" disabled={!rows().length} onClick={() => send.onFillExpected()}>
            {t("stock.counting.fill")}
          </Button>
          <Button variant="ghost" disabled={!s.countedCount} onClick={() => send.onClear()}>
            {t("stock.counting.clear")}
          </Button>
          <div class={Sel.flex1} />
          <Button onClick={() => send.onClose()}>{t("common.close")}</Button>
          <Button variant="primary" disabled={!s.canApply} onClick={() => send.onApply()}>
            {t("stock.counting.apply")}
          </Button>
        </div>
      </div>
    </DialogFrame>
  )
}

export function StockCountView(props: ViewProps): Element {
  return <StockCountScreen {...bridge.bindView(props, StockCountEmitter)} />
}

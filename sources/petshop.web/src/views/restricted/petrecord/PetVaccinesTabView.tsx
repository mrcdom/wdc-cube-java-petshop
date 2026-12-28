// The record's Vaccines tab: the vaccination card (each dose's status), the row editor, and saving the card whole.
import { Show, createEffect, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { PetVaccinesTabEmitter, type PetVaccinesTabState } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetVaccinesTabScope"
import type { VaccineLine } from "@root/generated/contract/presenter/restricted/petrecord/tabs/VaccineLine"
import { Button, DataGrid, DateField, Icon, TextField, type GridColumn } from "@root/components/ui"
import { formatDate } from "@root/format"
import { type MessageKey, segmentOf, t, tm } from "@root/i18n"
import Sel from "./pet-record-sel"
import { VaccineStatus } from "@root/generated/contract/presenter/restricted/petrecord/tabs/VaccineStatus"

export type PetVaccinesTabEvents = Pick<
  PetVaccinesTabEmitter,
  | "onAdd"
  | "onEdit"
  | "onSyncEditName"
  | "onSyncEditDate"
  | "onSyncEditBatch"
  | "onSyncEditNext"
  | "onApply"
  | "onCancelEdit"
  | "onDelete"
  | "onSave"
  | "onDiscard"
  | "onRetry"
>

/** Common vaccine names, offered as the field's suggestions. */
export const SUGGESTIONS = ["V8", "V10", "Antirrábica", "Gripe canina", "Giárdia", "Leishmaniose", "V4 felina", "V5 felina", "FeLV"]

/** A dose's status in words: "Up to date (01/10/2026)". */
export function statusLabel(row: VaccineLine): string {
  const status = t(`pets.vaccines.status.${segmentOf(row.status ?? VaccineStatus.NO_BOOSTER)}` as MessageKey)
  return row.next ? t("pets.vaccines.statusAt", { status, date: formatDate(row.next) }) : status
}

const isoOf = (date: Date) =>
  `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`

export function PetVaccinesTabScreen(props: { scope: PetVaccinesTabState; send: PetVaccinesTabEvents }): Element {
  const s = props.scope
  const send = props.send
  const rows = () => s.rows ?? []
  const [name, setName] = createSignal(s.editName ?? "")
  const [batch, setBatch] = createSignal(s.editBatch ?? "")
  createEffect(
    () => [s.editing, s.editName, s.editBatch] as const,
    ([, nextName, nextBatch]) => {
      setName(nextName ?? "")
      setBatch(nextBatch ?? "")
    },
  )
  const overdue = () => rows().filter((row) => row.status === VaccineStatus.OVERDUE).length
  const count = () => {
    const all = t("pets.vaccines.count", { count: String(rows().length) })
    return overdue() ? `${all} · ${t("pets.vaccines.overdue", { count: String(overdue()) })}` : all
  }
  const columns = (): GridColumn<VaccineLine>[] => [
    { id: "name", header: t("pets.vaccines.columns.name"), width: "minmax(140px, 2fr)", cell: (r) => <strong>{r.name}</strong> },
    { id: "date", header: t("pets.vaccines.columns.date"), width: "120px", cell: (r) => formatDate(r.date) },
    { id: "batch", header: t("pets.vaccines.columns.batch"), width: "120px", cell: (r) => r.batch || "—" },
    {
      id: "status",
      header: t("pets.vaccines.columns.status"),
      width: "minmax(180px, 2fr)",
      cell: (r) => <span>{statusLabel(r)}</span>,
    },
    {
      id: "actions",
      header: "",
      width: "88px",
      cell: (r) => (
        <Show when={!s.readOnly}>
          <span class={[Sel.flexItemsCenter, Sel.gap8]}>
            <button type="button" class={Sel.iconBtn} aria-label={t("pets.vaccines.edit", { name: r.name ?? "" })} onClick={() => send.onEdit(r.key ?? "")}>
              <Icon name="edit" size={16} />
            </button>
            <button type="button" class={Sel.iconBtn} aria-label={t("pets.vaccines.remove", { name: r.name ?? "" })} onClick={() => send.onDelete(r.key ?? "")}>
              <Icon name="trash" size={16} />
            </button>
          </span>
        </Show>
      ),
    },
  ]
  return (
    <div class={[Sel.flexCol, Sel.gap12]}>
      <div class={[Sel.flexItemsCenter, Sel.gap8]}>
        <strong>{s.loading && !rows().length ? t("pets.loading") : count()}</strong>
        <div class={Sel.flex1} />
        <Show when={!s.readOnly}>
          <Button size="sm" onClick={() => send.onAdd()}>
            {t("pets.vaccines.add")}
          </Button>
        </Show>
      </div>
      <Show when={s.editing}>
        <form
          class={[Sel.card, Sel.vaccineEdit, Sel.formGrid]}
          onSubmit={(event) => {
            event.preventDefault()
            send.onApply()
          }}
        >
          <TextField
            class={Sel.formSpan3}
            label={t("pets.vaccines.columns.name")}
            value={name()}
            onInput={(value) => {
              setName(value)
              send.onSyncEditName(value)
            }}
            autofocus
          />
          <DateField
            class={Sel.formSpan3}
            label={t("pets.vaccines.columns.date")}
            value={s.editDate ?? ""}
            onChange={(date) => send.onSyncEditDate(date ? isoOf(date) : "")}
          />
          <TextField
            class={Sel.formSpan2}
            label={t("pets.vaccines.columns.batch")}
            value={batch()}
            onInput={(value) => {
              setBatch(value)
              send.onSyncEditBatch(value)
            }}
          />
          <DateField
            class={Sel.formSpan3}
            label={t("pets.vaccines.columns.next")}
            value={s.editNext ?? ""}
            onChange={(date) => send.onSyncEditNext(date ? isoOf(date) : "")}
          />
          <Show when={s.editError}>
            <span class={[Sel.fieldError, Sel.formSpan12]} role="alert">
              {tm(s.editError)}
            </span>
          </Show>
          <div class={[Sel.formActions, Sel.formSpan12]}>
            <Button onClick={() => send.onCancelEdit()}>{t("common.cancel")}</Button>
            <Button type="submit" variant="primary">
              {s.editing === "new" ? t("pets.vaccines.include") : t("pets.vaccines.apply")}
            </Button>
          </div>
        </form>
      </Show>
      <DataGrid
        ariaLabel={t("pets.vaccines.gridAria")}
        class={Sel.vaccinesGrid}
        columns={columns()}
        rows={rows()}
        rowKey={(row) => row.key ?? ""}
        loading={s.loading}
        error={s.error ? tm(s.error.message) : undefined}
        onRetry={() => send.onRetry()}
        empty={t("pets.vaccines.empty")}
      />
      <Show when={s.saveError}>
        <p class={Sel.formError} role="alert">
          {tm(s.saveError?.message)}
        </p>
      </Show>
      <Show when={!s.readOnly}>
        <div class={Sel.formActions}>
          <Button disabled={!s.dirty || s.saving} onClick={() => send.onDiscard()}>
            {t("pets.discard")}
          </Button>
          <Button variant="primary" disabled={!s.dirty || s.saving} onClick={() => send.onSave()}>
            {s.saving ? t("pets.saving") : t("pets.vaccines.save")}
          </Button>
        </div>
      </Show>
    </div>
  )
}

export function PetVaccinesTabView(props: ViewProps): Element {
  return <PetVaccinesTabScreen {...bridge.bindView(props, PetVaccinesTabEmitter)} />
}

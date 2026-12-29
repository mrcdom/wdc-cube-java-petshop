// The pets' list: the search (sent once the typing stops, or on Enter), the species and size filters with their
// counts, the page as cards or as a grid, and the registration of a new pet.
import { For, Show, createEffect, createSignal, type Element } from "solid-js"
import { debounce } from "@solid-primitives/scheduled"
import bridge, { type ViewProps } from "@root/bridge"
import { PetListEmitter, type PetListState } from "@root/generated/contract/presenter/restricted/pets/list/PetListScope"
import type { PetCard } from "@root/generated/contract/presenter/restricted/structs/PetCard"
import { Button, DataGrid, PageHeader, Pagination, RadioGroup, Segmented, Select, TextField, type GridColumn } from "@root/components/ui"
import { formatNumber } from "@root/format"
import { t, tm } from "@root/i18n"
import { PetCardItem } from "./PetCardItem"
import { SIZES, detailLabel, kindLabel, sizeLabel, speciesLabel } from "./labels"
import Sel from "./pets-sel"
import { PetLayout } from "@root/generated/contract/presenter/restricted/pets/PetLayout"

export type PetListEvents = Pick<
  PetListEmitter,
  "onSearch" | "onSpecies" | "onSize" | "onPage" | "onView" | "onClearFilters" | "onRetry" | "onNew" | "onOpen"
>

/** How long the typing rests before the search goes. */
export const SEARCH_DELAY = 400

/** "All" in a filter's choices. */
const ALL = "*" as const

function withCount(label: string, count: number | undefined): string {
  return count === undefined ? label : t("pets.list.withCount", { label, qty: formatNumber(count) })
}

const columns = (): GridColumn<PetCard>[] => [
  {
    id: "photo",
    header: "",
    width: "56px",
    cell: (p) => <img class={Sel.thumb} src={bridge.downloadUrl(p.picture) ?? ""} alt="" loading="lazy" />,
  },
  { id: "name", header: t("pets.list.columns.name"), width: "minmax(140px, 1fr)", cell: (p) => <strong>{p.name}</strong> },
  { id: "kind", header: t("pets.list.columns.kind"), width: "minmax(180px, 2fr)", cell: (p) => <span>{kindLabel(p)}</span> },
  { id: "detail", header: t("pets.list.columns.detail"), width: "minmax(140px, 1fr)", cell: (p) => <span>{detailLabel(p)}</span> },
  { id: "size", header: t("pets.list.columns.size"), width: "110px", cell: (p) => sizeLabel(p.size) },
  { id: "owner", header: t("pets.list.columns.owner"), width: "minmax(180px, 2fr)", cell: (p) => <span>{p.customerName}</span> },
]

export function PetListScreen(props: { scope: PetListState; send: PetListEvents }): Element {
  const s = props.scope
  const send = props.send
  const [text, setText] = createSignal(s.search ?? "")
  createEffect(
    () => s.search ?? "",
    (search) => {
      setText(search)
    },
  )
  // the typing searches once it rests; Enter, at once
  const later = debounce(() => send.onSearch(text()), SEARCH_DELAY)
  const search = (now: boolean) => {
    later.clear()
    if (now) send.onSearch(text())
    else later()
  }

  const pets = () => s.pets ?? []
  const filtered = () => !!s.search || !!s.species || !!s.size
  const speciesOptions = () => {
    const counts = s.speciesCounts ?? []
    const all = counts.length ? counts.reduce((sum, each) => sum + (each.count ?? 0), 0) : undefined
    return [
      { value: ALL, label: withCount(t("pets.list.allSpecies"), all) },
      ...counts.map((each) => ({ value: each.code ?? "", label: withCount(speciesLabel(each.code, each.name), each.count) })),
    ]
  }
  const sizeOptions = () => {
    const counts = s.sizeCounts ?? []
    const all = counts.length ? counts.reduce((sum, each) => sum + (each.count ?? 0), 0) : undefined
    return [
      { value: ALL, label: withCount(t("pets.list.allSizes"), all) },
      ...SIZES.map((code) => ({
        value: code,
        label: withCount(sizeLabel(code), counts.length ? (counts.find((each) => each.code === code)?.count ?? 0) : undefined),
      })),
    ]
  }
  const countLabel = () =>
    s.loading && !pets().length
      ? t("pets.loading")
      : t("pets.list.count", { count: String(s.total ?? 0), total: formatNumber(s.total ?? 0) })
  const pagination = () => (
    <Pagination page={s.page ?? 1} pageSize={s.pageSize ?? 25} total={s.total ?? 0} onPage={(page) => send.onPage(page)} />
  )
  return (
    <div class={Sel.pageFill}>
      <PageHeader
        title={t("pets.title")}
        subtitle={countLabel()}
        actions={
          <>
            <Segmented
              ariaLabel={t("pets.list.viewAria")}
              options={[
                { value: PetLayout.CARDS, label: t("pets.list.cards") },
                { value: PetLayout.GRID, label: t("pets.list.grid") },
              ]}
              value={s.view ?? PetLayout.CARDS}
              onChange={(view) => send.onView(view)}
            />
            <Show when={s.canCreate}>
              <Button variant="primary" onClick={() => send.onNew()}>
                {t("pets.list.newPet")}
              </Button>
            </Show>
          </>
        }
      />
      <div class={Sel.toolbar}>
        <TextField
          class={Sel.toolbarSearch}
          type="search"
          placeholder={t("pets.list.searchPlaceholder")}
          value={text()}
          onInput={(value) => {
            setText(value)
            search(false)
          }}
          onEnter={() => search(true)}
        />
        <Select
          ariaLabel={t("pets.list.speciesAria")}
          options={speciesOptions()}
          value={s.species ?? ALL}
          onChange={(value) => send.onSpecies(value === ALL ? "" : value)}
        />
        <RadioGroup
          label={t("pets.list.size")}
          options={sizeOptions()}
          value={s.size ?? ALL}
          onChange={(value) => send.onSize(value === ALL ? null : value)}
        />
        <Button disabled={!filtered()} onClick={() => send.onClearFilters()}>
          {t("pets.list.clear")}
        </Button>
      </div>
      <Show
        when={s.view === PetLayout.GRID}
        fallback={
          <div class={Sel.cardsPage}>
            <Show when={s.error}>
              <p class={Sel.formError} role="alert">
                {tm(s.error?.message)}{" "}
                <Button size="sm" onClick={() => send.onRetry()}>
                  {t("pets.retry")}
                </Button>
              </p>
            </Show>
            <Show when={!s.loading && !s.error && !pets().length}>
              <p class={Sel.textSecondary}>{filtered() ? t("pets.list.emptyFiltered") : t("pets.list.empty")}</p>
            </Show>
            <div class={[Sel.cards, s.loading && Sel.gridLoading]}>
              <For each={pets()} keyed={(pet: PetCard) => pet.id}>
                {(pet) => <PetCardItem pet={pet()} withOwner onOpen={() => send.onOpen(pet().id ?? 0)} />}
              </For>
            </div>
            <div class={[Sel.card, Sel.petsPagination]}>{pagination()}</div>
          </div>
        }
      >
        <DataGrid
          ariaLabel={t("pets.list.gridAria")}
          columns={columns()}
          rows={pets()}
          rowKey={(pet) => pet.id ?? 0}
          onRowClick={(pet) => send.onOpen(pet.id ?? 0)}
          loading={s.loading}
          error={s.error ? tm(s.error.message) : undefined}
          onRetry={() => send.onRetry()}
          empty={t("pets.list.gridEmpty")}
          footer={pagination()}
        />
      </Show>
    </div>
  )
}

export function PetListView(props: ViewProps): Element {
  return <PetListScreen {...bridge.bindView(props, PetListEmitter)} />
}

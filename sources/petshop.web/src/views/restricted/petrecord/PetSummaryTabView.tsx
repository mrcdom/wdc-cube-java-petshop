// The record's Summary tab: the pet's picture, its facts, and its next vaccine (overdue, in the danger tone).
import { For, Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { PetSummaryTabEmitter, type PetSummaryTabState } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetSummaryTabScope"
import { formatDate, formatKg } from "@root/format"
import { t } from "@root/i18n"
import { ageLabel, sexLabel, sizeLabel } from "../pets/labels"
import Sel from "./pet-record-sel"
import { VaccineSummary } from "@root/generated/contract/presenter/restricted/petrecord/tabs/VaccineSummary"

export function PetSummaryTabScreen(props: { scope: PetSummaryTabState }): Element {
  const s = props.scope
  const pet = () => s.pet
  const items = () => {
    const p = pet()
    if (!p) return []
    const birth = p.birth ? `${formatDate(p.birth)} (${ageLabel(p.birth)})` : t("pets.summary.unknown")
    const weight = p.weightGrams
      ? t("pets.summary.weightAt", { weight: formatKg(p.weightGrams), date: formatDate(p.weightDate) })
      : t("pets.summary.noWeight")
    return [
      { label: t("pets.summary.labels.species"), value: p.speciesName ?? "" },
      { label: t("pets.summary.labels.breed"), value: p.breedName || t("pets.summary.noBreed") },
      { label: t("pets.summary.labels.size"), value: sizeLabel(p.size) },
      { label: t("pets.summary.labels.sex"), value: `${sexLabel(p.sex)}${p.neutered ? t("pets.summary.neutered") : ""}` },
      { label: t("pets.summary.labels.birth"), value: birth },
      { label: t("pets.summary.labels.coat"), value: p.coat || "—" },
      { label: t("pets.summary.labels.weight"), value: weight },
      { label: t("pets.summary.labels.owner"), value: p.customerName ?? "" },
      { label: t("pets.summary.labels.allergies"), value: p.allergies || t("pets.summary.noAllergies") },
    ]
  }
  const vaccines = () => {
    switch (s.vaccines) {
      case VaccineSummary.NEXT:
        return t("pets.summary.nextAt", { name: s.nextVaccine ?? "", date: formatDate(s.nextDate) })
      case VaccineSummary.NONE:
        return t("pets.summary.noVaccines")
      case VaccineSummary.NO_PENDING:
        return t("pets.summary.noPending")
      case VaccineSummary.FAILED:
        return t("pets.summary.vaccinesFailed")
      default:
        return t("pets.loading")
    }
  }
  return (
    <div class={Sel.summary}>
      <figure class={[Sel.card, Sel.portrait]}>
        <img src={bridge.downloadUrl(pet()?.picture) ?? ""} alt={t("pets.summary.photoOf", { name: pet()?.name ?? "" })} />
        <figcaption>{pet()?.name}</figcaption>
      </figure>
      <div class={[Sel.flexCol, Sel.gap12]}>
        <dl class={Sel.props}>
          <For each={items()}>
            {(item) => (
              <>
                <dt>{item.label}</dt>
                <dd>{item.value}</dd>
              </>
            )}
          </For>
        </dl>
        <Show when={s.vaccines !== VaccineSummary.LOADING}>
          <p class={s.overdue ? Sel.textDanger : Sel.textSecondary}>
            <strong>{s.overdue ? t("pets.summary.overdue") : t("pets.summary.next")}</strong>
            {vaccines()}
          </p>
        </Show>
      </div>
    </div>
  )
}

export function PetSummaryTabView(props: ViewProps): Element {
  return <PetSummaryTabScreen scope={bridge.bindView(props, PetSummaryTabEmitter).scope} />
}

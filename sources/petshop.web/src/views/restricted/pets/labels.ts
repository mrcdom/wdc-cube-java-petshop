// The words of the pets' codes and facts: the species, the sex, the size, the age, "dog · Labrador".
import { formatAge, todayIso } from "@root/format"
import { t, type MessageKey } from "@root/i18n"
import { AnimalSize } from "@root/generated/contract/br/com/wdc/petshop/api/pet/AnimalSize"

/** The text of `key`, or `fallback` when the catalog has none. */
function textOr(key: string, fallback: string): string {
  const text = t(key as MessageKey)
  return text === key ? fallback : text
}

/** A species by its id (dog, cat...), its name from the actions when it is not one of the catalog's. */
export const speciesLabel = (id: string | undefined, name?: string) =>
  name || (id ? textOr(`pets.species.${id}`, id) : "")

/** M or F. */
export const sexLabel = (code: string | undefined) => (code ? textOr(`pets.sexes.${code.toLowerCase()}`, code) : "")

/** S, M, L or XL. */
export const sizeLabel = (code: string | undefined) => (code ? textOr(`pets.sizes.${code.toLowerCase()}`, code) : "")

/** S, M, L or XL, short. */
export const sizeCodeLabel = (code: string | undefined) =>
  code ? textOr(`pets.sizeCodes.${code.toLowerCase()}`, code) : ""

/** An age ("3 years"), "newborn", or "unknown age". */
export function ageLabel(birth: string | null | undefined, today = todayIso()): string {
  return birth ? formatAge(birth, today) || t("pets.newborn") : t("pets.ageUnknown")
}

/** "Dog · Labrador", or "Dog · Mixed breed". */
export function kindLabel(pet: { speciesId?: string; speciesName?: string; breedName?: string }): string {
  return [speciesLabel(pet.speciesId, pet.speciesName), pet.breedName || t("pets.srd")].join(" · ")
}

/** "Female · 3 years". */
export function detailLabel(pet: { sex?: string; birth?: string | null }): string {
  return [sexLabel(pet.sex), ageLabel(pet.birth)].filter(Boolean).join(" · ")
}

/** The species, in the filter's order. */
export const SPECIES = ["dog", "cat", "bird", "rodent", "reptile", "fish"] as const

/** The sizes, from the smallest. */
export const SIZES = Object.values(AnimalSize)

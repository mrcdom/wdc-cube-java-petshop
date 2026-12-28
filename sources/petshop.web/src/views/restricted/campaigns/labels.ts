// The campaigns' words: a status and its tone, an audience in words.
import type { Tone } from "@root/components/ui"
import { t, type MessageKey } from "@root/i18n"
import { situationLabel } from "../customers/labels"

/** The species an audience takes. */
export const SPECIES = ["dog", "cat", "bird", "rodent", "reptile", "fish"]

/** The customers' situations an audience takes. */
export const SITUATIONS = ["ACTIVE", "INACTIVE", "DEBTOR"]

export const STATUS_TONES: Record<string, Tone> = { DRAFT: "neutral", SCHEDULED: "info", SENT: "ok" }

/** A status: "Draft", "Scheduled", "Sent". */
export const statusLabel = (code: string | undefined) =>
  code ? t(`campaigns.status.${code.toLowerCase()}` as MessageKey) : ""

/** A species of an audience: "Dogs", … */
export const speciesLabel = (code: string) => t(`campaigns.species.${code}` as MessageKey)

/** A situation of an audience: "Active", … */
export const audienceSituationLabel = (code: string) => t(`campaigns.situation.${code.toLowerCase()}` as MessageKey)

/** The audience in words: "Cats · São Paulo · active · email opt-in only". */
export function describeAudience(filter: string | undefined, unitName: (id: number) => string | undefined): string {
  let species: string | undefined
  let unitId: number | undefined
  let situation: string | undefined
  let marketing = false
  for (const part of (filter ?? "").split(";")) {
    const [key, value] = part.split("=").map((each) => each.trim()) as [string, string | undefined]
    if (!value) continue
    if (key === "species" && SPECIES.includes(value)) species = value
    else if (key === "unit" && /^\d{1,6}$/.test(value)) unitId = Number(value)
    else if (key === "marketing") marketing = value === "1"
    else if (key === "situation" && SITUATIONS.includes(value.toUpperCase())) situation = value.toUpperCase()
  }
  const parts = [species ? speciesLabel(species) : t("campaigns.audience.allOwners")]
  if (unitId !== undefined) parts.push(unitName(unitId) ?? t("campaigns.audience.unit", { id: String(unitId) }))
  if (situation) parts.push(audienceSituationLabel(situation).toLowerCase())
  if (marketing) parts.push(t("campaigns.audience.marketingOnly"))
  return parts.join(" · ")
}

export { situationLabel }

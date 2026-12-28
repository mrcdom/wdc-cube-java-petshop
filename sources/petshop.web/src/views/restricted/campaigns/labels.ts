// The campaigns' words: a status and its tone, an audience in words.
import type { Tone } from "@root/components/ui"
import type { AudienceItem } from "@root/generated/contract/presenter/restricted/campaigns/AudienceItem"
import { t, type MessageKey } from "@root/i18n"
import { situationLabel } from "../customers/labels"
import { CustomerSituation } from "@root/generated/contract/br/com/wdc/petshop/api/customer/CustomerSituation"

/** The species an audience takes. */
export const SPECIES = ["dog", "cat", "bird", "rodent", "reptile", "fish"]

/** The customers' situations an audience takes. */
export const SITUATIONS = Object.values(CustomerSituation)

export const STATUS_TONES: Record<string, Tone> = { DRAFT: "neutral", SCHEDULED: "info", SENT: "ok" }

/** A status: "Draft", "Scheduled", "Sent". */
export const statusLabel = (code: string | undefined) =>
  code ? t(`campaigns.status.${code.toLowerCase()}` as MessageKey) : ""

/** A species of an audience: "Dogs", … */
export const speciesLabel = (code: string) => t(`campaigns.species.${code}` as MessageKey)

/** A situation of an audience: "Active", … */
export const audienceSituationLabel = (code: string) => t(`campaigns.situation.${code.toLowerCase()}` as MessageKey)

/** The audience in words: "Cats · São Paulo · active · email opt-in only". */
export function describeAudience(audience: AudienceItem | undefined, unitName: (id: number) => string | undefined): string {
  const { speciesId, unitId, situation, marketing } = audience ?? {}
  const parts = [speciesId ? speciesLabel(speciesId) : t("campaigns.audience.allOwners")]
  if (unitId != null) parts.push(unitName(unitId) ?? t("campaigns.audience.unit", { id: String(unitId) }))
  if (situation) parts.push(audienceSituationLabel(situation).toLowerCase())
  if (marketing) parts.push(t("campaigns.audience.marketingOnly"))
  return parts.join(" · ")
}

export { situationLabel }

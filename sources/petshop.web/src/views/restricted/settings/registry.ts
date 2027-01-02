// The views of the settings: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { SettingsId } from "@root/generated/contract/presenter/restricted/settings/SettingsScope.id"
import { UnitSectionId } from "@root/generated/contract/presenter/restricted/settings/UnitSectionScope.id"
import { HoursSectionId } from "@root/generated/contract/presenter/restricted/settings/HoursSectionScope.id"
import { UsersSectionId } from "@root/generated/contract/presenter/restricted/settings/UsersSectionScope.id"
import { AppearanceSectionId } from "@root/generated/contract/presenter/restricted/settings/AppearanceSectionScope.id"
import { SettingsUserId } from "@root/generated/contract/presenter/restricted/settings/user/SettingsUserScope.id"

const view = onDemand(() => import("./views"))

export const SETTINGS: Registration[] = [
  { id: SettingsId, view: view("SettingsView") },
  { id: UnitSectionId, view: view("UnitSectionView") },
  { id: HoursSectionId, view: view("HoursSectionView") },
  { id: UsersSectionId, view: view("UsersSectionView") },
  { id: AppearanceSectionId, view: view("AppearanceSectionView") },
  { id: SettingsUserId, view: view("SettingsUserView") },
]

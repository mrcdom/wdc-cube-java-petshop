// The views of the settings: what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../../on-demand"
import { SettingsEmitter } from "@root/generated/contract/presenter/restricted/settings/SettingsScope"
import { UnitSectionEmitter } from "@root/generated/contract/presenter/restricted/settings/UnitSectionScope"
import { HoursSectionEmitter } from "@root/generated/contract/presenter/restricted/settings/HoursSectionScope"
import { UsersSectionEmitter } from "@root/generated/contract/presenter/restricted/settings/UsersSectionScope"
import { AppearanceSectionEmitter } from "@root/generated/contract/presenter/restricted/settings/AppearanceSectionScope"
import { SettingsUserEmitter } from "@root/generated/contract/presenter/restricted/settings/user/SettingsUserScope"

const view = onDemand(() => import("./views"))

export const SETTINGS: Registration[] = [
  { emitter: SettingsEmitter, view: view("SettingsView") },
  { emitter: UnitSectionEmitter, view: view("UnitSectionView") },
  { emitter: HoursSectionEmitter, view: view("HoursSectionView") },
  { emitter: UsersSectionEmitter, view: view("UsersSectionView") },
  { emitter: AppearanceSectionEmitter, view: view("AppearanceSectionView") },
  { emitter: SettingsUserEmitter, view: view("SettingsUserView") },
]

// The settings: the sections on the left and the one on show on the right. A section visited stays drawn (hidden), as
// the presentation keeps it alive: going back to it finds what was typed.
import { For, Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { SettingsEmitter, type SettingsState } from "@root/generated/contract/presenter/restricted/settings/SettingsScope"
import { PageHeader } from "@root/components/ui"
import { t } from "@root/i18n"
import { type Draw, drawView } from "../../draw"
import { SECTIONS, sectionLabel, sectionNote } from "./labels"
import Sel from "./settings-sel"
import { SettingsSection } from "@root/generated/contract/presenter/restricted/settings/SettingsSection"

export type SettingsEvents = Pick<SettingsEmitter, "onSelectSection">

export function SettingsScreen(props: { scope: SettingsState; send: SettingsEvents; draw: Draw }): Element {
  const s = props.scope
  const current = () => s.section ?? SettingsSection.UNIT
  const viewIdOf = (id: SettingsSection) => {
    switch (id) {
      case SettingsSection.HOURS:
        return s.hoursViewId
      case SettingsSection.USERS:
        return s.usersViewId
      case SettingsSection.APPEARANCE:
        return s.appearanceViewId
      default:
        return s.unitViewId
    }
  }
  return (
    <div>
      <PageHeader title={t("sections.settings")} subtitle={s.unitName} />
      <div class={Sel.layout}>
        <nav class={[Sel.nav, Sel.card]} aria-label={t("settings.sectionsAria")}>
          <For each={SECTIONS}>
            {(id) => (
              <button
                type="button"
                class={[Sel.navItem, id === current() && Sel.navOn]}
                aria-current={id === current() ? "page" : undefined}
                onClick={() => id !== current() && props.send.onSelectSection(id)}
              >
                {sectionLabel(id)}
              </button>
            )}
          </For>
        </nav>
        <div>
          <header class={Sel.head}>
            <h2 class={Sel.cardTitle}>{sectionLabel(current())}</h2>
            <p class={Sel.textSecondary}>{sectionNote(current())}</p>
          </header>
          <For each={SECTIONS}>
            {(id) => (
              <Show when={viewIdOf(id)}>
                <div class={Sel.section} hidden={id !== current()}>
                  {props.draw(viewIdOf(id))}
                </div>
              </Show>
            )}
          </For>
        </div>
      </div>
    </div>
  )
}

export function SettingsView(props: ViewProps) {
  return <SettingsScreen {...bridge.bindView(props, SettingsEmitter)} draw={drawView} />
}

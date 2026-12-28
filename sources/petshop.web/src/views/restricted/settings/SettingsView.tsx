// The settings: the sections on the left and the one on show on the right. A section visited stays drawn (hidden), as
// the presentation keeps it alive: going back to it finds what was typed.
import { For, Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { SettingsEmitter, type SettingsState } from "@root/generated/contract/presenter/restricted/settings/SettingsScope"
import { PageHeader } from "@root/components/ui"
import { t } from "@root/i18n"
import { type Draw, drawView } from "../../draw"
import { SECTIONS, sectionLabel, sectionNote } from "./labels"
import "./settings.css"

export type SettingsEvents = Pick<SettingsEmitter, "onSelectSection">

export function SettingsScreen(props: { scope: SettingsState; send: SettingsEvents; draw: Draw }): Element {
  const s = props.scope
  const current = () => s.section ?? "unit"
  const viewIdOf = (id: string) =>
    id === "hours" ? s.hoursViewId : id === "users" ? s.usersViewId : id === "appearance" ? s.appearanceViewId : s.unitViewId
  return (
    <div class="settings">
      <PageHeader title={t("sections.settings")} subtitle={s.unitName} />
      <div class="settings-layout">
        <nav class="settings-nav card" aria-label={t("settings.sectionsAria")}>
          <For each={SECTIONS}>
            {(id) => (
              <button
                type="button"
                class={["settings-nav-item", id === current() && "settings-nav-on"]}
                aria-current={id === current() ? "page" : undefined}
                onClick={() => id !== current() && props.send.onSelectSection(id)}
              >
                {sectionLabel(id)}
              </button>
            )}
          </For>
        </nav>
        <div class="settings-body">
          <header class="settings-head">
            <h2 class="card-title">{sectionLabel(current())}</h2>
            <p class="muted">{sectionNote(current())}</p>
          </header>
          <For each={SECTIONS}>
            {(id) => (
              <Show when={viewIdOf(id)}>
                <div class="settings-section" hidden={id !== current()}>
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

// The store's shell: the top bar (the menu's toggle, the brand, the unit, the tour, who, sign-out), the sections'
// menu and the section's screen.
import { For, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  NavItemEmitter,
  type NavItemState,
  RestrictedEmitter,
  type RestrictedState,
} from "@root/generated/contract/presenter/restricted/RestrictedScope"
import { Button, Icon, Select } from "@root/components/ui"
import { t, tm } from "@root/i18n"
import { type Draw, drawView } from "../draw"

export type RestrictedEvents = Pick<RestrictedEmitter, "onSelectUnit" | "onSignOut" | "onOpenTour" | "onToggleMenu">
export type NavItemEvents = Pick<NavItemEmitter, "onSelect">

export function RestrictedScreen(props: { scope: RestrictedState; send: RestrictedEvents; draw: Draw }): Element {
  const s = props.scope
  const units = () => (s.units ?? []).map((unit) => ({ value: String(unit.id), label: unit.label ?? "" }))
  return (
    <div class={["shell", !s.menuExpanded && "shell-collapsed"]}>
      <header class="topbar">
        <button
          type="button"
          class="topbar-menu"
          aria-label={s.menuExpanded ? t("shell.collapseMenu") : t("shell.expandMenu")}
          aria-pressed={s.menuExpanded ? "true" : "false"}
          onClick={() => props.send.onToggleMenu()}
        >
          <Icon name="menu" size={20} />
        </button>
        <div class="topbar-brand">
          <Icon name="paw" size={20} />
          <span>{t("common.brand")}</span>
        </div>
        <Select
          class="topbar-unit"
          ariaLabel={t("shell.unit")}
          options={units()}
          value={s.unitId == null ? undefined : String(s.unitId)}
          onChange={(value) => props.send.onSelectUnit(Number(value))}
          disabled={(s.units ?? []).length < 2}
        />
        <div class="spacer" />
        <Button variant="on-brand" size="sm" onClick={() => props.send.onOpenTour()}>
          {t("shell.tour")}
        </Button>
        <div class="topbar-user">
          {/* 30% lightness: the white initials keep 4.5:1 at any hue */}
          <span class="avatar" style={{ background: `hsl(${s.userHue ?? 0} 55% 30%)` }} aria-hidden="true">
            {s.userInitials}
          </span>
          <span class="topbar-user-label">
            {s.userName} · {tm(s.profileLabel)}
          </span>
        </div>
        <Button variant="on-brand" size="sm" icon="logout" onClick={() => props.send.onSignOut()}>
          {t("shell.signOut")}
        </Button>
      </header>
      <nav class="sidebar" aria-label={t("shell.sections")}>
        <For each={s.menuViewIds ?? []}>{(vsid) => props.draw(vsid, { collapsed: !s.menuExpanded })}</For>
      </nav>
      <main class="shell-body">{props.draw(s.contentViewId)}</main>
    </div>
  )
}

/** An item of the menu: not a link of its own, the section is where the shell's action goes. */
export function NavItemScreen(props: { scope: NavItemState; send: NavItemEvents; collapsed?: boolean }): Element {
  const s = props.scope
  return (
    <a
      href="#"
      class={["nav-item", s.current && "nav-item-current"]}
      aria-current={s.current ? "page" : undefined}
      title={props.collapsed ? tm(s.label) : undefined}
      onClick={(event) => {
        event.preventDefault()
        props.send.onSelect()
      }}
    >
      <Icon name={s.icon ?? ""} size={19} />
      <span class="nav-label">{tm(s.label)}</span>
    </a>
  )
}

export function RestrictedView(props: ViewProps): Element {
  return <RestrictedScreen {...bridge.bindView(props, RestrictedEmitter)} draw={drawView} />
}

export function NavItemView(props: ViewProps & { collapsed?: boolean }): Element {
  return <NavItemScreen {...bridge.bindView(props, NavItemEmitter)} collapsed={props.collapsed} />
}

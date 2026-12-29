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
import Sel from "./restricted-sel"

export type RestrictedEvents = Pick<RestrictedEmitter, "onSelectUnit" | "onSignOut" | "onOpenTour" | "onToggleMenu">
export type NavItemEvents = Pick<NavItemEmitter, "onSelect">

export function RestrictedScreen(props: { scope: RestrictedState; send: RestrictedEvents; draw: Draw }): Element {
  const s = props.scope
  const units = () => (s.units ?? []).map((unit) => ({ value: String(unit.id), label: unit.label ?? "" }))
  return (
    <div class={[Sel.shell, !s.menuExpanded && Sel.shellCollapsed]}>
      <header class={Sel.topbar}>
        <button
          type="button"
          class={Sel.topbarMenu}
          aria-label={s.menuExpanded ? t("shell.collapseMenu") : t("shell.expandMenu")}
          aria-pressed={s.menuExpanded ? "true" : "false"}
          onClick={() => props.send.onToggleMenu()}
        >
          <Icon name="menu" size={20} />
        </button>
        <div class={Sel.topbarBrand}>
          <Icon name="paw" size={20} />
          <span>{t("common.brand")}</span>
        </div>
        <Select
          class={Sel.topbarUnit}
          ariaLabel={t("shell.unit")}
          options={units()}
          value={s.unitId == null ? undefined : String(s.unitId)}
          onChange={(value) => props.send.onSelectUnit(Number(value))}
          disabled={(s.units ?? []).length < 2}
        />
        <div class={Sel.flex1} />
        <Button variant="on-brand" size="sm" onClick={() => props.send.onOpenTour()}>
          {t("shell.tour")}
        </Button>
        <div class={Sel.topbarUser}>
          {/* 30% lightness: the white initials keep 4.5:1 at any hue */}
          <span class={Sel.avatar} style={{ background: `hsl(${s.userHue ?? 0} 55% 30%)` }} aria-hidden="true">
            {s.userInitials}
          </span>
          <span class={Sel.topbarUserLabel}>
            {s.userName} · {tm(s.profileLabel)}
          </span>
        </div>
        <Button variant="on-brand" size="sm" icon="logout" onClick={() => props.send.onSignOut()}>
          {t("shell.signOut")}
        </Button>
      </header>
      <nav class={Sel.sidebar} aria-label={t("shell.sections")}>
        <For each={s.menuViewIds ?? []}>{(vsid) => props.draw(vsid, { collapsed: !s.menuExpanded })}</For>
      </nav>
      <main class={Sel.shellBody}>{props.draw(s.contentViewId)}</main>
    </div>
  )
}

/** An item of the menu: not a link of its own, the section is where the shell's action goes. */
export function NavItemScreen(props: { scope: NavItemState; send: NavItemEvents; collapsed?: boolean }): Element {
  const s = props.scope
  return (
    // a link to a section (aria-current marks the one shown); the section is entered by its event, the address
    // following, so its href is none of its own yet
    <a // NOSONAR typescript:S6844
      href="#"
      class={[Sel.navItem, s.current && Sel.navItemCurrent]}
      aria-current={s.current ? "page" : undefined}
      title={props.collapsed ? tm(s.label) : undefined}
      onClick={(event) => {
        event.preventDefault()
        props.send.onSelect()
      }}
    >
      <Icon name={s.icon ?? ""} size={19} />
      <span class={Sel.navLabel}>{tm(s.label)}</span>
    </a>
  )
}

export function RestrictedView(props: ViewProps): Element {
  return <RestrictedScreen {...bridge.bindView(props, RestrictedEmitter)} draw={drawView} />
}

export function NavItemView(props: ViewProps & { collapsed?: boolean }): Element {
  return <NavItemScreen {...bridge.bindView(props, NavItemEmitter)} collapsed={props.collapsed} />
}

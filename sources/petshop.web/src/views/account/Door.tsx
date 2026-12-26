// The door's frame: the brand background and a centered card.
import { type Element } from "solid-js"
import { Icon } from "@root/components/ui"
import { t } from "@root/i18n"

export function Door(props: { subtitle: string; children?: Element }): Element {
  return (
    <main class="door">
      <div class="door-card">
        <div class="door-brand">
          <span class="door-mark">
            <Icon name="paw" size={26} />
          </span>
          <div>
            <div class="door-name">{t("common.brand")}</div>
            <div class="door-subtitle">{props.subtitle}</div>
          </div>
        </div>
        {props.children}
      </div>
    </main>
  )
}

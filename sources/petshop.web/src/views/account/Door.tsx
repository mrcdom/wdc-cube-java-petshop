// The door's frame: the brand background and a centered card.
import { type Element } from "solid-js"
import { Icon } from "@root/components/ui"
import { t } from "@root/i18n"
import Sel from "./account-sel"

export function Door(props: { subtitle: string; children?: Element }): Element {
  return (
    <main class={Sel.door}>
      <div class={Sel.doorCard}>
        <div class={Sel.doorBrand}>
          <span class={Sel.doorMark}>
            <Icon name="paw" size={26} />
          </span>
          <div>
            <div class={Sel.doorName}>{t("common.brand")}</div>
            <div class={Sel.doorSubtitle}>{props.subtitle}</div>
          </div>
        </div>
        {props.children}
      </div>
    </main>
  )
}

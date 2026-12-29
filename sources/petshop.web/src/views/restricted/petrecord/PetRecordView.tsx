// A pet's record, wherever it is mounted: the header (the picture, the way back, the owner), the tabs (on a new pet,
// Data alone), and the tab on show, drawn by its own view.
import { Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { PetRecordEmitter, type PetRecordState } from "@root/generated/contract/presenter/restricted/petrecord/PetRecordScope"
import { Button, TabBar } from "@root/components/ui"
import { type MessageKey, segmentOf, t, tm } from "@root/i18n"
import { type Draw, drawView } from "../../draw"
import { ageLabel, kindLabel, sexLabel, sizeLabel } from "../pets/labels"
import Sel from "./pet-record-sel"
import { PetTab } from "@root/generated/contract/presenter/restricted/petrecord/PetTab"

export type PetRecordEvents = Pick<PetRecordEmitter, "onSelectTab" | "onBack" | "onOpenCustomer" | "onRetry">

/** The tabs, in the bar's order. */
export const TABS = Object.values(PetTab)

export function PetRecordScreen(props: { scope: PetRecordState; send: PetRecordEvents; draw: Draw }): Element {
  const s = props.scope
  const send = props.send
  const header = () => s.header
  const isNew = () => s.petId === undefined || s.petId === null
  const title = () => {
    if (isNew()) return t("pets.record.newPet")
    return header()?.name ?? (s.loading ? t("pets.loading") : t("pets.record.pet"))
  }
  const detail = () => {
    const h = header()
    if (!h) return ""
    return [
      kindLabel(h),
      sexLabel(h.sex),
      ageLabel(h.birth),
      t("pets.record.size", { size: sizeLabel(h.size).toLocaleLowerCase() }),
      h.neutered ? t("pets.record.neutered") : "",
    ]
      .filter(Boolean)
      .join(" · ")
  }
  const tabs = () =>
    (isNew() ? [PetTab.DATA] : TABS).map((code) => ({
      value: code,
      label: t(`pets.record.tabs.${segmentOf(code)}` as MessageKey),
    }))
  return (
    <div class={[Sel.flexCol, Sel.gap12]}>
      <header class={[Sel.card, Sel.head]}>
        <Show when={header()?.picture}>
          <img class={Sel.headPhoto} src={bridge.downloadUrl(header()?.picture) ?? ""} alt="" />
        </Show>
        <div class={Sel.headText}>
          <button type="button" class={[Sel.linkBtn, Sel.back]} onClick={() => send.onBack()}>
            ‹ {tm(s.origin) || t("pets.record.back")}
          </button>
          <h1 class={Sel.pageTitle}>{title()}</h1>
          <p class={Sel.pageSubtitle}>{detail()}</p>
        </div>
        <Show when={header()?.customerName}>
          <div class={Sel.headOwner}>
            <span class={Sel.fieldLabel}>{t("pets.record.owner")}</span>
            <Show when={s.canOpenCustomer} fallback={<strong>{header()?.customerName}</strong>}>
              <button type="button" class={Sel.linkBtn} onClick={() => send.onOpenCustomer()}>
                <strong>{header()?.customerName}</strong>
              </button>
            </Show>
          </div>
        </Show>
      </header>
      <Show when={s.error}>
        <p class={Sel.formError} role="alert">
          {tm(s.error?.message)}{" "}
          <Button size="sm" onClick={() => send.onRetry()}>
            {t("pets.retry")}
          </Button>
        </p>
      </Show>
      <TabBar
        ariaLabel={t("pets.record.tabsAria")}
        tabs={tabs()}
        value={s.recordTab ?? PetTab.SUMMARY}
        onChange={(tab) => send.onSelectTab(tab)}
      />
      {props.draw(s.tabBodyViewId)}
    </div>
  )
}

export function PetRecordView(props: ViewProps): Element {
  return <PetRecordScreen {...bridge.bindView(props, PetRecordEmitter)} draw={drawView} />
}

// A new service, in a dialog: its name, category, duration and price for each size, with what is wrong with them.
import { For, Show, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { ServiceNewEmitter, type ServiceNewState } from "@root/generated/contract/presenter/restricted/services/newservice/ServiceNewScope"
import { Button, DialogFrame, Select, TextField } from "@root/components/ui"
import { t, tm } from "@root/i18n"
import { categoryLabel, sizeLabel } from "./labels"
import Sel from "./services-sel"
import { AnimalSize } from "@root/generated/contract/br/com/wdc/petshop/api/pet/AnimalSize"

export type ServiceNewEvents = Pick<ServiceNewEmitter, "onSyncName" | "onCategory" | "onSyncMinutes" | "onSyncPrice" | "onSave" | "onClose">

/** The sizes, when the scope has not said them yet. */
const SIZES = Object.values(AnimalSize)

export function ServiceNewScreen(props: { scope: ServiceNewState; send: ServiceNewEvents }): Element {
  const s = props.scope
  const send = props.send
  // what the user types is the view's; the presentation's checks come back as errors
  const [name, setName] = createSignal(s.name ?? "")
  const [minutes, setMinutes] = createSignal(s.minutes ?? "60")
  const [prices, setPrices] = createSignal<string[]>([...(s.prices ?? ["", "", "", ""])])
  const sizes = () => s.sizes ?? SIZES
  return (
    <DialogFrame title={t("services.newService")} size="md" onClose={() => send.onClose()}>
      <div class={[Sel.flexCol, Sel.gap12]}>
        <Show when={s.failure}>
          <p class={Sel.formError} role="alert">
            {tm(s.failure)}
          </p>
        </Show>
        <div class={Sel.formGrid}>
          <TextField
            class={Sel.formSpan12}
            label={t("services.form.name")}
            value={name()}
            onInput={(value) => {
              setName(value)
              send.onSyncName(value)
            }}
            error={s.nameError ? tm(s.nameError) : undefined}
            autofocus
          />
          <Select
            class={Sel.formSpan8}
            label={t("services.form.category")}
            placeholder={t("services.form.choose")}
            options={(s.categories ?? []).flatMap((category) =>
              category.id ? [{ value: category.id, label: categoryLabel(category.id) }] : [],
            )}
            value={s.category}
            onChange={(value) => send.onCategory(value)}
            error={s.categoryError ? tm(s.categoryError) : undefined}
          />
          <TextField
            class={Sel.formSpan4}
            label={t("services.form.minutes")}
            value={minutes()}
            onInput={(value) => {
              setMinutes(value)
              send.onSyncMinutes(value)
            }}
            error={s.minutesError ? tm(s.minutesError) : undefined}
          />
          <For each={sizes()}>
            {(size, index) => (
              <TextField
                class={Sel.formSpan3}
                label={t("services.form.price", { size: sizeLabel(size) })}
                value={prices()[index()] ?? ""}
                onInput={(value) => {
                  setPrices((all) => all.map((each, at) => (at === index() ? value : each)))
                  send.onSyncPrice(size, value)
                }}
                error={(s.priceErrors ?? []).includes(size) ? t("services.form.priceRequired") : undefined}
                placeholder={t("services.form.pricePlaceholder")}
              />
            )}
          </For>
        </div>
        <div class={Sel.formActions}>
          <Button onClick={() => send.onClose()}>{t("common.cancel")}</Button>
          <Button variant="primary" onClick={() => send.onSave()}>
            {t("services.save")}
          </Button>
        </div>
      </div>
    </DialogFrame>
  )
}

export function ServiceNewView(props: ViewProps): Element {
  return <ServiceNewScreen {...bridge.bindView(props, ServiceNewEmitter)} />
}

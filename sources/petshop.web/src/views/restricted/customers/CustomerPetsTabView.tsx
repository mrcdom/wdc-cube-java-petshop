// The record's Pets tab: the customer's pets as cards (species and breed, sex, size, neutered).
import { For, Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  CustomerPetsTabEmitter,
  type CustomerPetsTabState,
} from "@root/generated/contract/presenter/restricted/customers/detail/CustomerPetsTabScope"
import { Button } from "@root/components/ui"
import { t, tm } from "@root/i18n"
import { sexLabel, sizeLabel } from "./labels"
import "./customers.css"

export type CustomerPetsTabEvents = Pick<CustomerPetsTabEmitter, "onRetry">

export function CustomerPetsTabScreen(props: { scope: CustomerPetsTabState; send: CustomerPetsTabEvents }): Element {
  const s = props.scope
  const pets = () => s.pets ?? []
  return (
    <div class="stack">
      <div class="row">
        <strong>
          {s.loading && !pets().length ? t("customers.loading") : t("customers.petsTab.count", { count: String(pets().length) })}
        </strong>
      </div>
      <Show when={s.error}>
        <p class="form-error" role="alert">
          {tm(s.error?.message)}{" "}
          <Button size="sm" onClick={() => props.send.onRetry()}>
            {t("customers.retry")}
          </Button>
        </p>
      </Show>
      <div class="pet-cards">
        <For each={pets()} keyed={(pet: { id?: number }) => pet.id}>
          {(pet) => (
            <article class="pet-card" data-pet={pet().id}>
              <strong>{pet().name}</strong>
              <span>{[pet().speciesName, pet().breedName || t("pets.srd")].join(" · ")}</span>
              <span>
                {[sexLabel(pet().sex), sizeLabel(pet().size), pet().neutered ? t("pets.record.neutered") : ""]
                  .filter(Boolean)
                  .join(" · ")}
              </span>
            </article>
          )}
        </For>
      </div>
    </div>
  )
}

export function CustomerPetsTabView(props: ViewProps): Element {
  return <CustomerPetsTabScreen {...bridge.bindView(props, CustomerPetsTabEmitter)} />
}

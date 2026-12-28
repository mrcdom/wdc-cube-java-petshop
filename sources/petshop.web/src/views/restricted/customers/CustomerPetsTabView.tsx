// The record's Pets tab: the customer's pets as cards, each opening its record inside the customer's, and registering
// a new one.
import { For, Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  CustomerPetsTabEmitter,
  type CustomerPetsTabState,
} from "@root/generated/contract/presenter/restricted/customers/detail/CustomerPetsTabScope"
import type { PetCard } from "@root/generated/contract/presenter/restricted/structs/PetCard"
import { Button } from "@root/components/ui"
import { t, tm } from "@root/i18n"
import { PetCardItem } from "../pets/PetCardItem"
import Sel from "./customers-sel"
import PetsSel from "@root/views/restricted/pets/pets-sel"

export type CustomerPetsTabEvents = Pick<CustomerPetsTabEmitter, "onRetry" | "onNew" | "onOpen">

export function CustomerPetsTabScreen(props: { scope: CustomerPetsTabState; send: CustomerPetsTabEvents }): Element {
  const s = props.scope
  const pets = () => s.pets ?? []
  return (
    <div class={[Sel.flexCol, Sel.gap12]}>
      <div class={[Sel.flexItemsCenter, Sel.gap8]}>
        <strong>
          {s.loading && !pets().length ? t("customers.loading") : t("customers.petsTab.count", { count: String(pets().length) })}
        </strong>
        <div class={Sel.flex1} />
        <Show when={s.canCreate}>
          <Button variant="primary" size="sm" onClick={() => props.send.onNew()}>
            {t("customers.petsTab.newPet")}
          </Button>
        </Show>
      </div>
      <Show when={s.error}>
        <p class={Sel.formError} role="alert">
          {tm(s.error?.message)}{" "}
          <Button size="sm" onClick={() => props.send.onRetry()}>
            {t("customers.retry")}
          </Button>
        </p>
      </Show>
      <div class={PetsSel.cards}>
        <For each={pets()} keyed={(pet: PetCard) => pet.id}>
          {(pet) => <PetCardItem pet={pet()} onOpen={() => props.send.onOpen(pet().id ?? 0)} />}
        </For>
      </div>
    </div>
  )
}

export function CustomerPetsTabView(props: ViewProps): Element {
  return <CustomerPetsTabScreen {...bridge.bindView(props, CustomerPetsTabEmitter)} />
}

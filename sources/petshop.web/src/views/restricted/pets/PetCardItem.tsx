// A pet's card (the pets' list, the customer's Pets tab): its picture, name, kind, sex and age, and its owner.
import { Show, type Element } from "solid-js"
import bridge from "@root/bridge"
import type { PetCard } from "@root/generated/contract/presenter/restricted/structs/PetCard"
import { detailLabel, kindLabel } from "./labels"
import Sel from "./pets-sel"

export function PetCardItem(props: { pet: PetCard; onOpen: () => void; withOwner?: boolean }): Element {
  const pet = () => props.pet
  return (
    <button type="button" class={Sel.petsCard} data-pet={pet().id} onClick={() => props.onOpen()}>
      <img class={Sel.cardPhoto} src={bridge.downloadUrl(pet().picture) ?? ""} alt="" loading="lazy" />
      <span class={Sel.cardName}>{pet().name}</span>
      <span class={Sel.cardKind}>{kindLabel(pet())}</span>
      <span class={Sel.cardDetail}>{detailLabel(pet())}</span>
      <Show when={props.withOwner && pet().customerName}>
        <span class={Sel.cardOwner}>{pet().customerName}</span>
      </Show>
    </button>
  )
}

// A pet's card (the pets' list, the customer's Pets tab): its picture, name, kind, sex and age, and its owner.
import { Show, type Element } from "solid-js"
import bridge from "@root/bridge"
import type { PetCard } from "@root/generated/contract/presenter/restricted/structs/PetCard"
import { detailLabel, kindLabel } from "./labels"
import "./pets.css"

export function PetCardItem(props: { pet: PetCard; onOpen: () => void; withOwner?: boolean }): Element {
  const pet = () => props.pet
  return (
    <button type="button" class="pet-card" data-pet={pet().id} onClick={() => props.onOpen()}>
      <img class="pet-card-photo" src={bridge.downloadUrl(pet().picture) ?? ""} alt="" loading="lazy" />
      <span class="pet-card-name">{pet().name}</span>
      <span class="pet-card-kind">{kindLabel(pet())}</span>
      <span class="pet-card-detail">{detailLabel(pet())}</span>
      <Show when={props.withOwner && pet().customerName}>
        <span class="pet-card-owner">{pet().customerName}</span>
      </Show>
    </button>
  )
}

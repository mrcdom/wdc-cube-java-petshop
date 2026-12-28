/** The CSS selectors of the pets module: its views take their classes from here, never from the scss. */
import GlobalSel from "@root/global-sel"

import "./pets.scss"

const PetsSel = {
  ...GlobalSel,

  petsCard: "ps-pets__card",
  cardDetail: "ps-pets__card-detail",
  cardKind: "ps-pets__card-kind",
  cardName: "ps-pets__card-name",
  cardOwner: "ps-pets__card-owner",
  cardPhoto: "ps-pets__card-photo",
  cards: "ps-pets__cards",
  cardsPage: "ps-pets__cards-page",
  petsPagination: "ps-pets__pagination",
  thumb: "ps-pets__thumb",
} as const

export default PetsSel

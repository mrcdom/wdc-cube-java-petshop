/** The CSS selectors of the pet-record module: its views take their classes from here, never from the scss. */
import GlobalSel from "@root/global-sel"

import "./pet-record.scss"

const PetRecordSel = {
  ...GlobalSel,

  attachments: "ps-pet-record__attachments",
  back: "ps-pet-record__back",
  form: "ps-pet-record__form",
  gallery: "ps-pet-record__gallery",
  galleryItem: "ps-pet-record__gallery-item",
  galleryMain: "ps-pet-record__gallery-main",
  head: "ps-pet-record__head",
  headOwner: "ps-pet-record__head-owner",
  headPhoto: "ps-pet-record__head-photo",
  headText: "ps-pet-record__head-text",
  neutered: "ps-pet-record__neutered",
  noteHead: "ps-pet-record__note-head",
  notesAttach: "ps-pet-record__notes-attach",
  offspring: "ps-pet-record__offspring",
  pedBranch: "ps-pet-record__ped-branch",
  pedDetail: "ps-pet-record__ped-detail",
  pedNode: "ps-pet-record__ped-node",
  pedNodeF: "ps-pet-record__ped-node--f",
  pedNodeM: "ps-pet-record__ped-node--m",
  pedParents: "ps-pet-record__ped-parents",
  pedRole: "ps-pet-record__ped-role",
  pedText: "ps-pet-record__ped-text",
  pedigree: "ps-pet-record__pedigree",
  photos: "ps-pet-record__photos",
  portrait: "ps-pet-record__portrait",
  props: "ps-pet-record__props",
  sex: "ps-pet-record__sex",
  summary: "ps-pet-record__summary",
  vaccineEdit: "ps-pet-record__vaccine-edit",
  vaccinesGrid: "ps-pet-record__vaccines-grid",
  weightBottom: "ps-pet-record__weight-bottom",
  weightGrid: "ps-pet-record__weight-grid",
} as const

export default PetRecordSel

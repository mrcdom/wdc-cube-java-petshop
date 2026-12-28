/** The CSS selectors of the campaigns module: its views take their classes from here, never from the scss. */
import { moduleSel } from "@root/global-sel"

import "./campaigns.scss"

const CampaignsSel = moduleSel({
  banner: "ps-campaigns__banner",
  bannerEmpty: "ps-campaigns__banner--empty",
  body: "ps-campaigns__body",
  campaignsCard: "ps-campaigns__card",
  editor: "ps-campaigns__editor",
  campaignsGrid: "ps-campaigns__grid",
  preview: "ps-campaigns__preview",
  recipients: "ps-campaigns__recipients",
  campaignsRecipients: "ps-campaigns__recipients",
  testCheck: "ps-campaigns__test-check",
  title: "ps-campaigns__title",
})

export default CampaignsSel

import { describe, expect, test } from "vitest"
import { type CampaignsEvents, CampaignsScreen } from "@root/views/restricted/campaigns/CampaignsView"
import { type CampaignEditorEvents, CampaignEditorScreen, previewHtml } from "@root/views/restricted/campaigns/CampaignEditorView"
import type { CampaignEditorState } from "@root/generated/contract/presenter/restricted/campaigns/editor/CampaignEditorScope"
import { describeAudience, statusLabel } from "@root/views/restricted/campaigns/labels"
import { t } from "@root/i18n"
import { button, click, draw, field, recorder, scoped, type } from "./support"
import CampaignsSel from "@root/views/restricted/campaigns/campaigns-sel"
import { CampaignEditorTab } from "@root/generated/contract/presenter/restricted/campaigns/editor/CampaignEditorTab"

describe("the campaigns' words", () => {
  test("word an audience and a status", () => {
    expect(describeAudience({ speciesId: "cat", speciesName: "Gato", unitId: 1, situation: "ACTIVE", marketing: true }, () => "São Paulo")).toBe(
      `Gato · São Paulo · ${t("campaigns.situation.active").toLowerCase()} · ${t("campaigns.audience.marketingOnly")}`,
    )
    expect(describeAudience({}, () => undefined)).toBe(t("campaigns.audience.allOwners"))
    expect(statusLabel("SCHEDULED")).toBe(t("campaigns.status.scheduled"))
    expect(previewHtml("<p>Oi</p>", "/x.png")).toContain('<img src="/x.png"')
    // the banner's address stays the image's attribute
    const frame = document.createElement("div")
    frame.innerHTML = previewHtml("", '/x.png" onerror="alert(1)')
    expect(frame.querySelector("img")?.getAttribute("onerror")).toBeNull()
    expect(frame.querySelector("img")?.getAttribute("src")).toBe('/x.png" onerror="alert(1)')
  })
})

describe("the campaigns' list", () => {
  test("draws the cards, filters and opens one", () => {
    const { send, sent } = recorder<CampaignsEvents>()
    const host = draw(() => (
      <CampaignsScreen
        scope={{
          loading: false,
          rows: [
            { id: 3, title: "Inverno", status: "DRAFT", audience: { speciesId: "dog" }, recipientCount: 0 },
            { id: 4, title: "Verão", status: "SENT", audience: {}, recipientCount: 1200 },
          ],
          units: [],
        }}
        send={send}
      />
    ))
    expect(host.textContent).toContain(t("campaigns.list.pendingAudience"))
    expect(host.textContent).toContain(t("campaigns.status.sent"))
    click(host.querySelector(`.${CampaignsSel.campaignsCard}`))
    click(button(host, t("campaigns.list.newCampaign")))
    expect(sent).toEqual([
      { event: "onOpen", args: [3] },
      { event: "onNew", args: [] },
    ])
  })

  test("pages when the status has more campaigns than a page", () => {
    const { send, sent } = recorder<CampaignsEvents>()
    const host = draw(() => (
      <CampaignsScreen
        scope={{ loading: false, rows: [{ id: 3, title: "Inverno", status: "DRAFT", audience: {} }], units: [], page: 1, pageSize: 25, total: 30 }}
        send={send}
      />
    ))
    expect(host.textContent).toContain(t("components.ui.pageOf", { page: "1", pages: "2" }))
    click(host.querySelector(`button[aria-label="${t("components.ui.nextPage")}"]`))
    expect(sent).toEqual([{ event: "onPage", args: [2] }])
  })
})

describe("the campaign's editor", () => {
  test("a new one: the title typed, saved as a draft; the audience waits for it", () => {
    const { send, sent } = recorder<CampaignEditorEvents>()
    draw(() => <CampaignEditorScreen scope={{ tab: CampaignEditorTab.CONTENT, status: "DRAFT", subject: "", html: "<p></p>" }} send={send} />)
    const dialog = document.querySelector("[role=dialog]") as HTMLElement
    expect(button(dialog, t("campaigns.editor.schedule")).disabled).toBe(true)
    type(field(dialog, t("campaigns.editor.subject")), "Tosa de inverno")
    click(button(dialog, t("campaigns.editor.saveDraft")))
    expect(sent).toEqual([
      { event: "subject", args: ["Tosa de inverno"] },
      { event: "onSave", args: [] },
    ])
  })

  test("a campaign just saved is titled by what was typed", () => {
    // the field's writer keeps what is typed in the state, so the title follows it
    const { scope, send } = scoped<CampaignEditorState, CampaignEditorEvents>({ campaignId: 9, tab: CampaignEditorTab.CONTENT, status: "DRAFT", subject: "" })
    draw(() => <CampaignEditorScreen scope={scope} send={send} />)
    const dialog = document.querySelector("[role=dialog]") as HTMLElement
    type(field(dialog, t("campaigns.editor.subject")), "Tosa de inverno")
    expect(dialog.querySelector("h2")?.textContent).toBe(t("campaigns.editor.titleOf", { title: "Tosa de inverno" }))
  })

  test("the audience's sample picks who gets the test", () => {
    const { send, sent } = recorder<CampaignEditorEvents>()
    draw(() => (
      <CampaignEditorScreen
        scope={{
          campaignId: 9,
          tab: CampaignEditorTab.AUDIENCE,
          status: "DRAFT",
          marketing: true,
          audienceTotal: 2,
          recipients: [{ id: 5, name: "Maria", email: "maria@x.com", unitName: "SP", situation: "ACTIVE", petCount: 1 }],
          testIds: [],
          units: [],
        }}
        send={send}
      />
    ))
    const dialog = document.querySelector("[role=dialog]") as HTMLElement
    expect(dialog.textContent).toContain(t("campaigns.editor.audienceTotal", { count: "2", total: "2" }))
    click(dialog.querySelector(`.${CampaignsSel.testCheck}`))
    click(button(dialog, t("campaigns.editor.calculate")))
    expect(sent).toEqual([
      { event: "onToggleTest", args: [5] },
      { event: "onCalculate", args: [] },
    ])
  })

  test("a sent one is read only", () => {
    draw(() => <CampaignEditorScreen scope={{ campaignId: 4, tab: CampaignEditorTab.CONTENT, status: "SENT", subject: "Verão" }} send={recorder<CampaignEditorEvents>().send} />)
    const dialog = document.querySelector("[role=dialog]") as HTMLElement
    expect(dialog.textContent).toContain(t("campaigns.editor.readOnly"))
    expect(dialog.textContent).not.toContain(t("campaigns.editor.saveDraft"))
  })
})

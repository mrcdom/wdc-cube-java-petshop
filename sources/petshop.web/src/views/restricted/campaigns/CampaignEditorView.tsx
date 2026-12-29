// A campaign's editor, in a dialog: Content (the title and the e-mail in the rich editor), Audience (the filters, the
// total, the sample and who gets the test) and Preview (the e-mail with its banner, in a sandboxed frame).
import { Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { CampaignEditorEmitter, type CampaignEditorState } from "@root/generated/contract/presenter/restricted/campaigns/editor/CampaignEditorScope"
import type { Recipient } from "@root/generated/contract/presenter/restricted/campaigns/editor/Recipient"
import {
  Badge,
  Button,
  Checkbox,
  DataGrid,
  DialogFrame,
  RichEditor,
  Select,
  TabBar,
  TextField,
  type GridColumn,
} from "@root/components/ui"
import { formatNumber } from "@root/format"
import { t, tm } from "@root/i18n"
import { SITUATIONS, STATUS_TONES, audienceSituationLabel, situationLabel, statusLabel } from "./labels"
import Sel from "./campaigns-sel"
import { CampaignEditorTab } from "@root/generated/contract/presenter/restricted/campaigns/editor/CampaignEditorTab"

export type CampaignEditorEvents = Pick<
  CampaignEditorEmitter,
  | "onClose"
  | "onSelectTab"
  | "subject"
  | "html"
  | "onSpecies"
  | "onUnit"
  | "onSituation"
  | "onMarketing"
  | "onCalculate"
  | "onToggleTest"
  | "onSave"
  | "onSchedule"
  | "onDelete"
  | "onSendTest"
>

/** Any: the filters' first option. */
const ANY = "*" as const

/**
 * The e-mail as the preview draws it: the banner, then the body (sanitized by the server). The banner's address goes
 * in as the image's attribute, by the DOM, never spliced into the markup.
 */
export function previewHtml(html: string | undefined, bannerUrl: string | undefined): string {
  let banner = ""
  if (bannerUrl) {
    const image = document.createElement("img")
    image.setAttribute("src", bannerUrl)
    image.setAttribute("alt", "")
    image.setAttribute("style", "max-width:100%")
    banner = `<p>${image.outerHTML}</p>`
  }
  return `<div style="font-family:Arial,sans-serif;max-width:640px;margin:0 auto">${banner}${html ?? ""}</div>`
}

export function CampaignEditorScreen(props: { scope: CampaignEditorState; send: CampaignEditorEvents }): Element {
  const s = props.scope
  const send = props.send
  const readOnly = () => s.status === "SENT"
  const isNew = () => s.campaignId == null
  // what is typed is the view's; a campaign read or saved brings the presentation's
  const audienceLabel = () => {
    if (isNew()) return t("campaigns.editor.saveFirst")
    if (s.audienceTotal == null) return t("campaigns.editor.chooseAudience")
    return t("campaigns.editor.audienceTotal", { count: String(s.audienceTotal), total: formatNumber(s.audienceTotal) })
  }
  const columns = (): GridColumn<Recipient>[] => [
    {
      id: "test",
      header: t("campaigns.editor.colTest"),
      width: "64px",
      align: "center",
      cell: (r) => (
        <input
          type="checkbox"
          class={Sel.testCheck}
          aria-label={t("campaigns.editor.testFor", { name: r.name ?? "" })}
          checked={(s.testIds ?? []).includes(r.id ?? 0)}
          onChange={() => send.onToggleTest(r.id ?? 0)}
        />
      ),
    },
    { id: "name", header: t("campaigns.editor.colOwner"), width: "minmax(160px, 2fr)", cell: (r) => <span>{r.name}</span> },
    { id: "email", header: t("campaigns.editor.colEmail"), width: "minmax(180px, 2fr)", cell: (r) => <span>{r.email}</span> },
    { id: "unit", header: t("campaigns.editor.colUnit"), width: "120px", cell: (r) => <span>{r.unitName}</span> },
    { id: "situation", header: t("campaigns.editor.colSituation"), width: "110px", cell: (r) => <span>{situationLabel(r.situation)}</span> },
    { id: "pets", header: t("campaigns.editor.colPets"), width: "64px", align: "right", cell: (r) => <span>{r.petCount}</span> },
  ]
  // the title as typed: a save sends back no title it already has
  const title = () => (isNew() ? t("campaigns.editor.newTitle") : t("campaigns.editor.titleOf", { title: (s.subject ?? "") }))
  return (
    <DialogFrame title={title()} size="lg" onClose={() => send.onClose()}>
      <div class={[Sel.flexCol, Sel.gap12, Sel.editor]}>
        <div class={[Sel.flexItemsCenter, Sel.gap8]}>
          <Badge tone={STATUS_TONES[s.status ?? ""] ?? "neutral"}>{statusLabel(s.status)}</Badge>
          <Show when={readOnly()}>
            <span class={Sel.textSecondary}>{t("campaigns.editor.readOnly")}</span>
          </Show>
        </div>
        <TabBar
          ariaLabel={t("campaigns.editor.tabs")}
          tabs={[
            { value: CampaignEditorTab.CONTENT, label: t("campaigns.editor.tabContent") },
            { value: CampaignEditorTab.AUDIENCE, label: t("campaigns.editor.tabAudience") },
            { value: CampaignEditorTab.PREVIEW, label: t("campaigns.editor.tabPreview") },
          ]}
          value={s.tab ?? CampaignEditorTab.CONTENT}
          onChange={(value) => send.onSelectTab(value)}
        />
        <Show when={s.message}>
          <p class={s.messageIsError ? Sel.formError : Sel.notice} role={s.messageIsError ? "alert" : "status"}>
            {tm(s.message)}
          </p>
        </Show>
        <Show when={!s.loading} fallback={<p class={Sel.textSecondary}>{t("campaigns.editor.loading")}</p>}>
          <Show when={(s.tab ?? CampaignEditorTab.CONTENT) === CampaignEditorTab.CONTENT}>
            <TextField
              label={t("campaigns.editor.subject")}
              value={s.subject ?? ""}
              onInput={send.subject}
              readOnly={readOnly()}
            />
            <div class={Sel.field}>
              <span class={Sel.fieldLabel}>{t("campaigns.editor.email")}</span>
              <RichEditor
                value={s.html ?? ""}
                onChange={(html) => send.html(html)}
                readOnly={readOnly()}
                ariaLabel={t("campaigns.editor.body")}
                placeholder={t("campaigns.editor.bodyPlaceholder")}
              />
            </div>
          </Show>
          <Show when={s.tab === CampaignEditorTab.AUDIENCE}>
            <div class={Sel.formGrid}>
              <Select
                class={Sel.formSpan4}
                label={t("campaigns.editor.species")}
                options={[{ value: ANY, label: t("campaigns.editor.allSpecies") }, ...(s.speciesOptions ?? []).map((species) => ({ value: species.id ?? "", label: species.name ?? "" }))]}
                value={s.species ?? ANY}
                onChange={(value) => send.onSpecies(value === ANY ? "" : value)}
                disabled={readOnly()}
              />
              <Select
                class={Sel.formSpan4}
                label={t("campaigns.editor.unit")}
                options={[
                  { value: ANY, label: t("campaigns.editor.allUnits") },
                  ...(s.units ?? []).map((unit) => ({ value: String(unit.id), label: unit.name ?? "" })),
                ]}
                value={s.unitId ? String(s.unitId) : ANY}
                onChange={(value) => send.onUnit(value === ANY ? 0 : Number(value))}
                disabled={readOnly()}
              />
              <Select
                class={Sel.formSpan4}
                label={t("campaigns.editor.ownerSituation")}
                options={[
                  { value: ANY, label: t("campaigns.editor.anySituation") },
                  ...SITUATIONS.map((id) => ({ value: id, label: audienceSituationLabel(id) })),
                ]}
                value={s.situation ?? ANY}
                onChange={(value) => send.onSituation(value === ANY ? null : value)}
                disabled={readOnly()}
              />
            </div>
            <div class={[Sel.flexItemsCenter, Sel.gap8]}>
              <Checkbox
                label={t("campaigns.editor.marketing")}
                checked={!!s.marketing}
                onChange={(on) => send.onMarketing(on ? 1 : 0)}
                disabled={readOnly()}
              />
              <div class={Sel.flex1} />
              <Button disabled={!!s.audienceLoading || isNew()} onClick={() => send.onCalculate()}>
                {s.audienceLoading ? t("campaigns.editor.calculating") : t("campaigns.editor.calculate")}
              </Button>
            </div>
            <strong>{audienceLabel()}</strong>
            <Show when={s.recipients?.length}>
              <span class={Sel.textSecondary}>{t("campaigns.editor.sampleHint")}</span>
              <DataGrid
                class={Sel.recipientGrid}
                ariaLabel={t("campaigns.editor.sample")}
                rowKey={(r) => r.id ?? 0}
                columns={columns()}
                rows={s.recipients ?? []}
                loading={!!s.audienceLoading}
              />
            </Show>
          </Show>
          <Show when={s.tab === CampaignEditorTab.PREVIEW}>
            {/* no scripts: the e-mail is only read */}
            <iframe
              class={Sel.preview}
              title={t("campaigns.editor.preview")}
              sandbox="allow-same-origin"
              srcdoc={previewHtml(s.html, bridge.downloadUrl(s.banner) ?? undefined)}
            />
          </Show>
        </Show>
        <div class={Sel.formActions}>
          <Show when={!isNew() && !readOnly()}>
            <Button variant="danger" disabled={!!s.saving} onClick={() => send.onDelete()}>
              {t("campaigns.editor.delete")}
            </Button>
          </Show>
          <div class={Sel.flex1} />
          <Show when={!isNew()}>
            <Button
              disabled={!!s.saving || !s.testIds?.length}
              title={s.testIds?.length ? "" : t("campaigns.editor.sendTestHint")}
              onClick={() => send.onSendTest()}
            >
              {t("campaigns.editor.sendTest")}
              {s.testIds?.length ? ` (${s.testIds.length})` : ""}
            </Button>
          </Show>
          <Button onClick={() => send.onClose()}>{t("campaigns.editor.close")}</Button>
          <Show when={!readOnly()}>
            <Button disabled={!!s.saving} onClick={() => send.onSave()}>
              {s.saving ? t("campaigns.editor.saving") : t("campaigns.editor.saveDraft")}
            </Button>
            <Button variant="primary" disabled={!!s.saving || isNew()} onClick={() => send.onSchedule()}>
              {t("campaigns.editor.schedule")}
            </Button>
          </Show>
        </div>
      </div>
    </DialogFrame>
  )
}

export function CampaignEditorView(props: ViewProps) {
  return <CampaignEditorScreen {...bridge.bindView(props, CampaignEditorEmitter)} />
}

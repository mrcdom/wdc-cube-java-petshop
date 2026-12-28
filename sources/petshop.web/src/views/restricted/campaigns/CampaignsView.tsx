// The campaigns: the status filter and the cards with their banners; a card opens the editor.
import { For, Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { CampaignsEmitter, type CampaignsState } from "@root/generated/contract/presenter/restricted/campaigns/CampaignsScope"
import { Badge, Button, PageHeader, RadioGroup } from "@root/components/ui"
import { formatNumber } from "@root/format"
import { t, tm } from "@root/i18n"
import { STATUS_TONES, describeAudience, statusLabel } from "./labels"
import "./campaigns.css"

export type CampaignsEvents = Pick<CampaignsEmitter, "onFilter" | "onNew" | "onOpen" | "onRetry">

/** Every status: the filter's first option. */
const ALL = "*"

const FILTERS = ["DRAFT", "SCHEDULED", "SENT"]

export function CampaignsScreen(props: { scope: CampaignsState; send: CampaignsEvents }): Element {
  const s = props.scope
  const send = props.send
  const unitName = (id: number) => (s.units ?? []).find((unit) => unit.id === id)?.name
  return (
    <div class="campaigns">
      <PageHeader
        title={t("campaigns.title")}
        subtitle={s.loading ? t("campaigns.list.loading") : t("campaigns.list.count", { count: String(s.rows?.length ?? 0) })}
        actions={
          <Button variant="primary" onClick={() => send.onNew()}>
            {t("campaigns.list.newCampaign")}
          </Button>
        }
      />
      <div class="toolbar">
        <RadioGroup
          label={t("campaigns.list.statusLabel")}
          options={[
            { value: ALL, label: t("campaigns.statusFilter.all") },
            ...FILTERS.map((status) => ({ value: status, label: t(`campaigns.statusFilter.${status.toLowerCase()}` as never) })),
          ]}
          value={s.status ?? ALL}
          onChange={(value) => send.onFilter(value === ALL ? "" : value)}
        />
      </div>
      <Show when={s.error}>
        <p class="form-error" role="alert">
          {tm(s.error?.message)}{" "}
          <Button size="sm" onClick={() => send.onRetry()}>
            {t("campaigns.list.retry")}
          </Button>
        </p>
      </Show>
      <div class="campaign-grid">
        <For each={s.rows ?? []}>
          {(row) => (
            <button type="button" class="campaign-card" onClick={() => send.onOpen(row.id ?? 0)}>
              <div class="campaign-banner">
                <Show when={row.banner} fallback={<span class="campaign-banner-empty">{row.title}</span>}>
                  <img src={bridge.downloadUrl(row.banner) ?? ""} alt="" loading="lazy" />
                </Show>
              </div>
              <div class="campaign-body">
                <div class="row">
                  <strong class="campaign-title">{row.title}</strong>
                  <div class="spacer" />
                  <Badge tone={STATUS_TONES[row.status ?? ""] ?? "neutral"}>{statusLabel(row.status)}</Badge>
                </div>
                <span class="muted">{describeAudience(row.audienceFilter, unitName)}</span>
                <span class="campaign-recipients">
                  {row.status === "DRAFT"
                    ? t("campaigns.list.pendingAudience")
                    : t("campaigns.list.recipients", { count: String(row.recipientCount ?? 0), total: formatNumber(row.recipientCount) })}
                </span>
              </div>
            </button>
          )}
        </For>
      </div>
      <Show when={!s.loading && !s.rows?.length && !s.error}>
        <p class="muted">{t("campaigns.list.empty")}</p>
      </Show>
    </div>
  )
}

export function CampaignsView(props: ViewProps) {
  return <CampaignsScreen {...bridge.bindView(props, CampaignsEmitter)} />
}

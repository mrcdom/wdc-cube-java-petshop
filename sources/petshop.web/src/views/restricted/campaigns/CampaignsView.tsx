// The campaigns: the status filter, a page of cards with their banners and the pages; a card opens the editor.
import { For, Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { CampaignsEmitter, type CampaignsState } from "@root/generated/contract/presenter/restricted/campaigns/CampaignsScope"
import { Badge, Button, PageHeader, Pagination, RadioGroup } from "@root/components/ui"
import { formatNumber } from "@root/format"
import { t, tm } from "@root/i18n"
import { STATUS_TONES, describeAudience, statusLabel } from "./labels"
import Sel from "./campaigns-sel"
import { CampaignStatus } from "@root/generated/contract/br/com/wdc/petshop/api/campaign/CampaignStatus"

export type CampaignsEvents = Pick<CampaignsEmitter, "onFilter" | "onNew" | "onOpen" | "onRetry" | "onPage">

/** Every status: the filter's first option. */
const ALL = "*" as const

const FILTERS = Object.values(CampaignStatus)

export function CampaignsScreen(props: { scope: CampaignsState; send: CampaignsEvents }): Element {
  const s = props.scope
  const send = props.send
  const unitName = (id: number) => (s.units ?? []).find((unit) => unit.id === id)?.name
  return (
    <div>
      <PageHeader
        title={t("campaigns.title")}
        subtitle={s.loading ? t("campaigns.list.loading") : t("campaigns.list.count", { count: String(s.total ?? 0) })}
        actions={
          <Button variant="primary" onClick={() => send.onNew()}>
            {t("campaigns.list.newCampaign")}
          </Button>
        }
      />
      <div class={Sel.toolbar}>
        <RadioGroup
          label={t("campaigns.list.statusLabel")}
          options={[
            { value: ALL, label: t("campaigns.statusFilter.all") },
            ...FILTERS.map((status) => ({ value: status, label: t(`campaigns.statusFilter.${status.toLowerCase()}` as never) })),
          ]}
          value={s.status ?? ALL}
          onChange={(value) => send.onFilter(value === ALL ? null : value)}
        />
      </div>
      <Show when={s.error}>
        <p class={Sel.formError} role="alert">
          {tm(s.error?.message)}{" "}
          <Button size="sm" onClick={() => send.onRetry()}>
            {t("campaigns.list.retry")}
          </Button>
        </p>
      </Show>
      <div class={Sel.campaignsGrid}>
        <For each={s.rows ?? []}>
          {(row) => (
            <button type="button" class={Sel.campaignsCard} onClick={() => send.onOpen(row.id ?? 0)}>
              <div class={Sel.banner}>
                <Show when={row.banner} fallback={<span class={Sel.bannerEmpty}>{row.title}</span>}>
                  <img src={bridge.downloadUrl(row.banner) ?? ""} alt="" loading="lazy" />
                </Show>
              </div>
              <div class={Sel.body}>
                <div class={[Sel.flexItemsCenter, Sel.gap8]}>
                  <strong class={Sel.title}>{row.title}</strong>
                  <div class={Sel.flex1} />
                  <Badge tone={STATUS_TONES[row.status ?? ""] ?? "neutral"}>{statusLabel(row.status)}</Badge>
                </div>
                <span class={Sel.textSecondary}>{describeAudience(row.audience, unitName)}</span>
                <span class={Sel.recipients}>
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
        <p class={Sel.textSecondary}>{t("campaigns.list.empty")}</p>
      </Show>
      <Show when={(s.total ?? 0) > (s.pageSize ?? 25)}>
        <Pagination page={s.page ?? 1} pageSize={s.pageSize ?? 25} total={s.total ?? 0} onPage={(page) => send.onPage(page)} />
      </Show>
    </div>
  )
}

export function CampaignsView(props: ViewProps) {
  return <CampaignsScreen {...bridge.bindView(props, CampaignsEmitter)} />
}

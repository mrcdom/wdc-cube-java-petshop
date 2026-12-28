// The users and profiles: the staff, by name; a row opens the user's dialog.
import { type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { UsersSectionEmitter, type UsersSectionState } from "@root/generated/contract/presenter/restricted/settings/UsersSectionScope"
import type { UserItem } from "@root/generated/contract/presenter/restricted/settings/UserItem"
import { Button, DataGrid, type GridColumn } from "@root/components/ui"
import { t } from "@root/i18n"
import { profileLabel } from "../schedule/labels"
import { SectionFrame } from "./SectionFrame"
import Sel from "./settings-sel"

export type UsersSectionEvents = Pick<UsersSectionEmitter, "onRetry" | "onOpenUser" | "onNewUser">

const columns = (): GridColumn<UserItem>[] => [
  { id: "name", header: t("settings.users.name"), width: "minmax(180px, 2fr)", cell: (u) => <span>{u.name}</span> },
  { id: "login", header: t("settings.users.login"), width: "120px", cell: (u) => <span>{u.login}</span> },
  { id: "profile", header: t("settings.users.profile"), width: "140px", cell: (u) => <span>{profileLabel(u.profile)}</span> },
  { id: "units", header: t("settings.users.units"), width: "minmax(160px, 2fr)", cell: (u) => <span>{(u.units ?? []).join(", ")}</span> },
]

export function UsersSectionScreen(props: { scope: UsersSectionState; send: UsersSectionEvents }): Element {
  const s = props.scope
  const send = props.send
  return (
    <SectionFrame scope={s} onRetry={() => send.onRetry()}>
      <div class={[Sel.flexItemsCenter, Sel.gap8]}>
        <span class={Sel.textSecondary}>{t("settings.users.count", { count: String((s.rows ?? []).length) })}</span>
        <div class={Sel.flex1} />
        <Button variant="primary" onClick={() => send.onNewUser()}>
          {t("settings.users.add")}
        </Button>
      </div>
      <DataGrid
        ariaLabel={t("settings.users.aria")}
        rowKey={(u) => u.id ?? 0}
        columns={columns()}
        rows={s.rows ?? []}
        onRowClick={(u) => send.onOpenUser(u.id ?? 0)}
        loading={!!s.loading}
      />
    </SectionFrame>
  )
}

export function UsersSectionView(props: ViewProps) {
  return <UsersSectionScreen {...bridge.bindView(props, UsersSectionEmitter)} />
}

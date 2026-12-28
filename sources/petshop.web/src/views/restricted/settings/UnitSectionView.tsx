// The store's details: its name and monthly goal; its city and state, read only.
import { type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { UnitSectionEmitter, type UnitSectionState } from "@root/generated/contract/presenter/restricted/settings/UnitSectionScope"
import { Button, Card, TextField } from "@root/components/ui"
import { t } from "@root/i18n"
import { typed } from "./labels"
import { SectionFrame } from "./SectionFrame"

export type UnitSectionEvents = Pick<UnitSectionEmitter, "onRetry" | "onSyncName" | "onSyncGoal" | "onSave">

export function UnitSectionScreen(props: { scope: UnitSectionState; send: UnitSectionEvents }): Element {
  const s = props.scope
  const send = props.send
  const [name, setName] = typed(() => s.name ?? "")
  const [goal, setGoal] = typed(() => s.goal ?? "")
  return (
    <SectionFrame scope={s} onRetry={() => send.onRetry()}>
      <Card>
        <form
          class="stack"
          onSubmit={(event) => {
            event.preventDefault()
            send.onSave()
          }}
        >
          <div class="form-grid">
            <TextField
              class="span-6"
              label={t("settings.unit.name")}
              value={name()}
              onInput={(value) => {
                setName(value)
                send.onSyncName(value)
              }}
            />
            <TextField class="span-4" label={t("settings.unit.city")} value={s.city ?? ""} readOnly />
            <TextField class="span-2" label={t("settings.unit.state")} value={s.state ?? ""} readOnly />
            <TextField
              class="span-4"
              label={t("settings.unit.goal")}
              value={goal()}
              onInput={(value) => {
                setGoal(value)
                send.onSyncGoal(value)
              }}
            />
          </div>
          <div class="form-actions">
            <Button type="submit" variant="primary" disabled={!!s.saving}>
              {s.saving ? t("settings.saving") : t("settings.save")}
            </Button>
          </div>
        </form>
      </Card>
    </SectionFrame>
  )
}

export function UnitSectionView(props: ViewProps) {
  return <UnitSectionScreen {...bridge.bindView(props, UnitSectionEmitter)} />
}

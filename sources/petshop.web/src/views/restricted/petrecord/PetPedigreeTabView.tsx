// The record's Pedigree tab: the tree up to the great-grandparents (each relative opens in the same record) and the
// offspring.
import { For, Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { PetPedigreeTabEmitter, type PetPedigreeTabState } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetPedigreeTabScope"
import type { PedigreeItem } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PedigreeItem"
import { Button } from "@root/components/ui"
import { t, tm, type MessageKey } from "@root/i18n"
import { sexLabel } from "../pets/labels"
import "./pet-record.css"

export type PetPedigreeTabEvents = Pick<PetPedigreeTabEmitter, "onOpenPet" | "onRetry">

/** The pedigree's own roles, by the path from the root. */
const ROLES: Record<string, string> = {
  father: "father",
  mother: "mother",
  "father.father": "fatherFather",
  "father.mother": "fatherMother",
  "mother.father": "motherFather",
  "mother.mother": "motherMother",
}

/** A relative's role by its path ("father.mother.father" → "Great-grandsire"); empty at the root. */
export function roleOf(path: string | undefined): string {
  if (!path) return ""
  const role = ROLES[path]
  if (role) return t(`pets.pedigree.roles.${role}` as MessageKey)
  return path.endsWith("father") ? t("pets.pedigree.roles.greatGrandfather") : t("pets.pedigree.roles.greatGrandmother")
}

const yearOf = (birth: string | undefined | null) => (birth ? birth.slice(0, 4) : "")

function PedigreeNode(props: { item: PedigreeItem; onOpen: (id: number) => void }): Element {
  const item = () => props.item
  const known = () => item().petId !== undefined && item().petId !== null
  return (
    <div class="ped-branch">
      <button
        type="button"
        class={["ped-node", `ped-${item().sex}`]}
        disabled={!known()}
        onClick={() => known() && props.onOpen(item().petId ?? 0)}
      >
        <Show when={item().picture}>
          <img src={bridge.downloadUrl(item().picture) ?? ""} alt="" />
        </Show>
        <span class="ped-text">
          <span class="ped-role">{roleOf(item().path)}</span>
          <strong>{known() ? item().name : t("pets.pedigree.unknown")}</strong>
          <span class="ped-detail">{known() ? [item().breedName || t("pets.srd"), yearOf(item().birth)].filter(Boolean).join(" · ") : ""}</span>
        </span>
      </button>
      <Show when={(item().parents ?? []).length}>
        <div class="ped-parents">
          <For each={item().parents ?? []}>{(parent) => <PedigreeNode item={parent} onOpen={props.onOpen} />}</For>
        </div>
      </Show>
    </div>
  )
}

export function PetPedigreeTabScreen(props: { scope: PetPedigreeTabState; send: PetPedigreeTabEvents }): Element {
  const s = props.scope
  const send = props.send
  const offspring = () => s.offspring ?? []
  return (
    <div class="stack">
      <div class="row">
        <h2 class="card-title">{t("pets.pedigree.title")}</h2>
        <span class="muted">
          {s.loading
            ? t("pets.loading")
            : s.knownCount
              ? t("pets.pedigree.known", { count: String(s.knownCount) })
              : t("pets.pedigree.noneKnown")}
        </span>
      </div>
      <Show when={s.error}>
        <p class="form-error" role="alert">
          {tm(s.error?.message)}{" "}
          <Button size="sm" onClick={() => send.onRetry()}>
            {t("pets.retry")}
          </Button>
        </p>
      </Show>
      <div class="card pedigree">
        <Show when={s.tree}>{(tree) => <PedigreeNode item={tree()} onOpen={(id) => send.onOpenPet(id)} />}</Show>
      </div>
      <div class="row">
        <h2 class="card-title">{t("pets.pedigree.children")}</h2>
        <Show when={!offspring().length}>
          <span class="muted">{t("pets.pedigree.noChildren")}</span>
        </Show>
      </div>
      <div class="offspring">
        <For each={offspring()}>
          {(child) => (
            <button type="button" class="ped-node" onClick={() => send.onOpenPet(child.petId ?? 0)}>
              <img src={bridge.downloadUrl(child.picture) ?? ""} alt="" />
              <span class="ped-text">
                <strong>{child.name}</strong>
                <span class="ped-detail">{[sexLabel(child.sex), yearOf(child.birth)].filter(Boolean).join(" · ")}</span>
              </span>
            </button>
          )}
        </For>
      </div>
    </div>
  )
}

export function PetPedigreeTabView(props: ViewProps): Element {
  return <PetPedigreeTabScreen {...bridge.bindView(props, PetPedigreeTabEmitter)} />
}

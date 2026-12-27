// The record's Data tab: a new pet's registration (its owner chosen, unless the record fixes one) or the pet's,
// changed in place. Each field is the view's while the user types and goes to the presentation as it is typed.
import { Show, createEffect, createSignal, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { PetDataTabEmitter, type PetDataTabState } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetDataTabScope"
import { Button, Checkbox, DateField, Fieldset, RadioGroup, Select, TextField } from "@root/components/ui"
import { t, tm } from "@root/i18n"
import { type Draw, drawView } from "../../draw"
import { SIZES, SPECIES, sexLabel, sizeCodeLabel, sizeLabel, speciesLabel } from "../pets/labels"
import "./pet-record.css"

export type PetDataTabEvents = Pick<
  PetDataTabEmitter,
  | "onSyncName"
  | "onSyncSpecies"
  | "onSyncBreed"
  | "onSyncSize"
  | "onSyncSex"
  | "onSyncCoat"
  | "onSyncBirth"
  | "onSyncNeutered"
  | "onSyncAllergies"
  | "onSave"
  | "onCancel"
>

/** The longest allergies text. */
const MAX_ALLERGIES = 200

/** "No breed" in the breed's choices. */
const NONE = "0"

function typed(from: () => string) {
  const [value, setValue] = createSignal(from())
  createEffect(from, (next) => {
    setValue(next)
  })
  return [value, setValue] as const
}

const isoOf = (date: Date) =>
  `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`

export function PetDataTabScreen(props: { scope: PetDataTabState; send: PetDataTabEvents; draw: Draw }): Element {
  const s = props.scope
  const send = props.send
  const [name, setName] = typed(() => s.name ?? "")
  const [coat, setCoat] = typed(() => s.coat ?? "")
  const [allergies, setAllergies] = typed(() => s.allergies ?? "")
  const error = (message: PetDataTabState["nameError"]) => (message ? tm(message) : undefined)
  const breeds = () => [
    { value: NONE, label: t("pets.data.noBreed") },
    ...(s.breeds ?? []).map((breed) => ({ value: String(breed.id), label: breed.name ?? "" })),
  ]
  return (
    <form
      class="stack pet-form"
      onSubmit={(event) => {
        event.preventDefault()
        if (!s.readOnly) send.onSave()
      }}
    >
      <Show when={s.isNew}>
        <Fieldset legend={t("pets.data.owner")}>
          <Show when={s.customerPickerViewId} fallback={<strong>{s.customerName}</strong>}>
            {props.draw(s.customerPickerViewId)}
          </Show>
          <Show when={s.customerError}>
            <span class="field-error">{tm(s.customerError)}</span>
          </Show>
        </Fieldset>
      </Show>
      <Fieldset legend={t("pets.data.identification")}>
        <div class="form-grid">
          <TextField
            class="span-4"
            label={t("pets.data.name")}
            value={name()}
            onInput={(value) => {
              setName(value)
              send.onSyncName(value)
            }}
            readOnly={s.readOnly}
            error={error(s.nameError)}
          />
          <Select
            class="span-4"
            label={t("pets.data.species")}
            options={SPECIES.map((id) => ({ value: id, label: speciesLabel(id) }))}
            value={s.speciesId}
            onChange={(value) => send.onSyncSpecies(value)}
            disabled={s.readOnly}
          />
          <Select
            class="span-4"
            label={s.loadingBreeds ? t("pets.data.breedLoading") : t("pets.data.breed")}
            options={breeds()}
            value={s.breedId === undefined || s.breedId === null ? NONE : String(s.breedId)}
            onChange={(value) => send.onSyncBreed(Number(value))}
            disabled={s.readOnly}
          />
          <Select
            class="span-4"
            label={t("pets.data.size")}
            options={SIZES.map((code) => ({ value: code, label: t("pets.data.sizeOption", { label: sizeLabel(code), code: sizeCodeLabel(code) }) }))}
            value={s.size}
            onChange={(value) => send.onSyncSize(value)}
            disabled={s.readOnly}
          />
          <RadioGroup
            class="span-4 pet-sex"
            label={t("pets.data.sex")}
            options={[
              { value: "M", label: sexLabel("M") },
              { value: "F", label: sexLabel("F") },
            ]}
            value={s.sex ?? "M"}
            onChange={(value) => send.onSyncSex(value)}
            disabled={s.readOnly}
          />
          <DateField
            class="span-4"
            label={t("pets.data.birth")}
            value={s.birth ?? ""}
            onChange={(date) => send.onSyncBirth(date ? isoOf(date) : "")}
            error={error(s.birthError)}
            readOnly={s.readOnly}
          />
          <TextField
            class="span-4"
            label={t("pets.data.coat")}
            value={coat()}
            onInput={(value) => {
              setCoat(value)
              send.onSyncCoat(value)
            }}
            readOnly={s.readOnly}
          />
          <Checkbox
            class="span-8 pet-neutered"
            label={t("pets.data.neutered")}
            checked={!!s.neutered}
            onChange={(checked) => send.onSyncNeutered(checked)}
            disabled={s.readOnly}
          />
          <TextField
            class="span-12"
            label={t("pets.data.allergies", { count: String(allergies().length), max: String(MAX_ALLERGIES) })}
            multiline
            value={allergies()}
            onInput={(value) => {
              setAllergies(value)
              send.onSyncAllergies(value)
            }}
            readOnly={s.readOnly}
          />
        </div>
      </Fieldset>
      <Show when={s.error}>
        <p class="form-error" role="alert">
          {tm(s.error?.message)}
        </p>
      </Show>
      <Show when={!s.readOnly}>
        <div class="form-actions">
          <Button disabled={s.saving} onClick={() => send.onCancel()}>
            {t("common.cancel")}
          </Button>
          <Button type="submit" variant="primary" disabled={s.saving || (!s.dirty && !s.isNew)}>
            {s.saving ? t("pets.saving") : s.isNew ? t("pets.data.register") : t("common.save")}
          </Button>
        </div>
      </Show>
    </form>
  )
}

export function PetDataTabView(props: ViewProps): Element {
  return <PetDataTabScreen {...bridge.bindView(props, PetDataTabEmitter)} draw={drawView} />
}

/*
 * Copyright (c) WeDoCode. MIT License (see LICENSE).
 *
 * A search field with suggestions, over a presentation on the server: what is typed goes as a search (`onSearch`,
 * 250 ms after the last key, two letters at least), and the suggestions come back in the scope (`options`, with the
 * text they were found for). On top of Kobalte's Combobox, which keeps the ARIA combobox pattern (the label, the
 * active descendant, the arrows, Enter, Escape, the list dismissed outside); its filter is off: the server's options
 * are what it found.
 */
import type { JSX } from "@solidjs/web"
import { Combobox, useComboboxContext } from "@kobalte/core/combobox"
import { debounce } from "@solid-primitives/scheduled"
import { createSignal, createUniqueId, Show, type Element } from "solid-js"
import { t } from "@root/i18n"
import { Icon } from "../icon/icon"
import { dialogOf } from "./portal-mount"
import Sel from "@root/global-sel"

export type AutocompleteOption = { id: number; label: string }

export type AutocompleteProps = {
  label?: string
  placeholder?: string
  /** The choice's text; `undefined`: no choice, the field searches. */
  selectedLabel?: string
  /** The suggestions, found for `searched`: shown while it is still what was typed. */
  options: readonly AutocompleteOption[]
  searched: string | undefined
  /** A search is on its way. */
  loading?: boolean
  onSearch: (text: string) => void
  onPick: (id: number) => void
  onClear: () => void
  readOnly?: boolean
  error?: string
  class?: JSX.ClassValue
  /** The wait after the last key, in ms. */
  delay?: number
  /** The fewest letters a search takes. */
  minLetters?: number
}

/**
 * What a field reaches of Kobalte's combobox state, which only its context has: the input's text (Kobalte keeps it,
 * with no prop to drive it), and whether an option is highlighted.
 */
export type ComboboxReach = { setText: (value: string) => void; highlighted: () => boolean }

/** Hands the combobox's reach to the field that draws it; rendered inside the Combobox. */
export function ComboboxReachOf(props: { ref: (reach: ComboboxReach) => void }): Element {
  const context = useComboboxContext()
  props.ref({
    setText: (value) => context.setInputValue(value),
    highlighted: () => context.listState().selectionManager().focusedKey() != null,
  })
  return null
}

/**
 * With a choice, its text and an "x" to clear it; without one, a field that searches as the user types. The text
 * typed and the highlighted item are the view's; the list opens once the scope's options are for what was typed.
 */
export function Autocomplete(props: AutocompleteProps): Element {
  const [text, setText] = createSignal("")
  const [wanted, setWanted] = createSignal(false)
  const later = debounce((value: string) => props.onSearch(value), props.delay ?? 250)
  let combobox: ComboboxReach | undefined
  let control: HTMLElement | undefined

  const minLetters = () => props.minLetters ?? 2
  const typed = () => text().trim()
  const ready = () => typed().length >= minLetters() && props.searched === typed()
  /** The suggestions of what was typed: the scope's, once they are for it. */
  const options = () => (ready() ? (props.options as AutocompleteOption[]) : [])

  const search = (value: string) => {
    setText(value)
    later.clear()
    if (value.trim().length >= minLetters()) later(value.trim())
  }

  const pick = (option: AutocompleteOption | null) => {
    if (!option) return
    later.clear()
    setWanted(false)
    combobox?.setText("")
    props.onPick(option.id)
  }

  const labelId = `${createUniqueId()}-label`

  return (
    <Show
      when={props.selectedLabel === undefined}
      fallback={
        <div class={[Sel.field, props.class]}>
          <Show when={props.label}>
            <span class={Sel.fieldLabel} id={labelId}>
              {props.label}
            </span>
          </Show>
          <fieldset class={[Sel.input, Sel.autocompleteChosen]} aria-labelledby={props.label ? labelId : undefined}>
            <span class={Sel.selectValue}>{props.selectedLabel}</span>
            <Show when={!props.readOnly}>
              <button
                type="button"
                class={[Sel.iconBtn, Sel.autocompleteClear]}
                aria-label={t("components.ui.clear")}
                onClick={() => props.onClear()}
              >
                <Icon name="close" size={14} />
              </button>
            </Show>
          </fieldset>
          <Show when={props.error}>
            <span class={Sel.fieldError}>{props.error}</span>
          </Show>
        </div>
      }
    >
      <Combobox<AutocompleteOption>
        class={[Sel.field, props.class]}
        options={options()}
        optionValue="id"
        optionTextValue="label"
        optionLabel="label"
        value={null}
        onChange={pick}
        defaultFilter={() => true}
        allowsEmptyCollection
        noResetInputOnBlur
        open={wanted() && ready()}
        onOpenChange={(isOpen) => setWanted(isOpen)}
        onInputChange={search}
        placeholder={props.placeholder}
        readOnly={props.readOnly}
        validationState={props.error ? "invalid" : "valid"}
        itemComponent={(itemProps) => (
          <Combobox.Item item={itemProps.item} class={Sel.selectItem}>
            <Combobox.ItemLabel>{itemProps.item.rawValue.label}</Combobox.ItemLabel>
          </Combobox.Item>
        )}
      >
        <ComboboxReachOf ref={(reach) => (combobox = reach)} />
        <Show when={props.label}>
          <Combobox.Label class={Sel.fieldLabel}>{props.label}</Combobox.Label>
        </Show>
        <Combobox.Control<AutocompleteOption, "div"> ref={(el: HTMLDivElement) => (control = el)} class={Sel.autocompleteBox}>
          <Combobox.Input
            class={Sel.input}
            aria-label={props.label ? undefined : props.placeholder}
            onFocus={() => typed().length >= minLetters() && setWanted(true)}
          />
          <Show when={props.loading}>
            <span class={Sel.autocompleteSpinner} aria-hidden="true" />
          </Show>
        </Combobox.Control>
        <Combobox.Portal mount={dialogOf(control)}>
          {/* the focus stays in the input: inside a dialog the press would take it to the dialog, and the list, left,
              would close before the click picked anything */}
          <Combobox.Content class={Sel.popover} onMouseDown={(event: MouseEvent) => event.preventDefault()}>
            <Combobox.Listbox class={Sel.selectListbox} aria-label={props.label ? undefined : props.placeholder} />
            <Show when={options().length === 0}>
              <output class={Sel.autocompleteNone}>{t("components.ui.notFound")}</output>
            </Show>
          </Combobox.Content>
        </Combobox.Portal>
        <Combobox.ErrorMessage class={Sel.fieldError}>{props.error}</Combobox.ErrorMessage>
      </Combobox>
    </Show>
  )
}

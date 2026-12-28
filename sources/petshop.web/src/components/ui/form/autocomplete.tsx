/*
 * Copyright (c) WeDoCode. MIT License (see LICENSE).
 *
 * A search field with suggestions, over a presentation on the server: what is typed goes as a search (`onSearch`,
 * 250 ms after the last key, two letters at least), and the suggestions come back in the scope (`options`, with the
 * text they were found for). Ported from the TypeScript pet shop's, whose search answered a promise.
 */
import type { JSX } from "@solidjs/web"
import { createSignal, createUniqueId, For, onCleanup, Show, type Element } from "solid-js"
import { t } from "@root/i18n"
import { Icon } from "../icon/icon"
import Sel from "@root/global-sel"

export type AutocompleteOption = { id: number; label: string }

export type AutocompleteProps = {
  label?: string
  placeholder?: string
  /** The choice's text; `undefined`: no choice, the field searches. */
  selectedLabel?: string | undefined
  /** The suggestions, found for `searched`: shown while it is still what was typed. */
  options: readonly AutocompleteOption[]
  searched: string | undefined
  /** A search is on its way. */
  loading?: boolean
  onSearch: (text: string) => void
  onPick: (id: number) => void
  onClear: () => void
  readOnly?: boolean
  error?: string | undefined
  class?: JSX.ClassValue
  /** The wait after the last key, in ms. */
  delay?: number
  /** The fewest letters a search takes. */
  minLetters?: number
}

/**
 * With a choice, its text and an "x" to clear it; without one, a field that searches as the user types. The text
 * typed, the open list and the highlighted item are the view's.
 */
export function Autocomplete(props: AutocompleteProps): Element {
  const [text, setText] = createSignal("")
  const [open, setOpen] = createSignal(false)
  const [active, setActive] = createSignal(0)
  let timer: ReturnType<typeof setTimeout> | undefined
  onCleanup(() => clearTimeout(timer))

  const typed = () => text().trim()
  const enough = () => typed().length >= (props.minLetters ?? 2)
  /** The suggestions of what was typed: the scope's, once they are for it. */
  const options = () => (enough() && props.searched === typed() ? props.options : [])
  const showing = () => open() && enough() && props.searched === typed()

  const search = (value: string) => {
    setText(value)
    clearTimeout(timer)
    setActive(0)
    if (value.trim().length < (props.minLetters ?? 2)) {
      setOpen(false)
      return
    }
    setOpen(true)
    timer = setTimeout(() => props.onSearch(value.trim()), props.delay ?? 250)
  }

  const pick = (option: AutocompleteOption) => {
    setOpen(false)
    setText("")
    props.onPick(option.id)
  }

  // the label names the field and its list; the list's options are the field's active descendant (WCAG 1.3.1, 4.1.2)
  const id = createUniqueId()
  const inputId = `${id}-input`
  const listId = `${id}-list`
  const optionId = (index: number) => `${id}-option-${index}`

  return (
    <div class={[Sel.field, props.class]}>
      <Show when={props.label}>
        <label class={Sel.fieldLabel} id={`${id}-label`} for={inputId}>
          {props.label}
        </label>
      </Show>
      <Show
        when={props.selectedLabel === undefined}
        fallback={
          <div class={[Sel.input, Sel.autocompleteChosen]}>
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
          </div>
        }
      >
        <div class={Sel.autocompleteBox}>
          <input
            id={inputId}
            class={Sel.input}
            role="combobox"
            aria-expanded={showing() ? "true" : "false"}
            aria-autocomplete="list"
            aria-controls={listId}
            aria-activedescendant={showing() && options()[active()] ? optionId(active()) : undefined}
            aria-label={props.label ? undefined : props.placeholder}
            placeholder={props.placeholder}
            value={text()}
            readonly={props.readOnly}
            onInput={(event) => search(event.currentTarget.value)}
            onFocus={() => enough() && setOpen(true)}
            onBlur={() => setTimeout(() => setOpen(false), 150)}
            onKeyDown={(event) => {
              const list = options()
              if (event.key === "ArrowDown") {
                event.preventDefault()
                setOpen(true)
                setActive((i) => Math.min(list.length - 1, i + 1))
              } else if (event.key === "ArrowUp") {
                event.preventDefault()
                setActive((i) => Math.max(0, i - 1))
              } else if (event.key === "Enter" && showing() && list[active()]) {
                event.preventDefault()
                pick(list[active()]!)
              } else if (event.key === "Escape") {
                setOpen(false)
              }
            }}
          />
          <Show when={props.loading}>
            <span class={Sel.autocompleteSpinner} aria-hidden="true" />
          </Show>
          <Show when={showing()}>
            <ul
              id={listId}
              class={[Sel.popover, Sel.autocompleteList]}
              role="listbox"
              aria-labelledby={props.label ? `${id}-label` : undefined}
              aria-label={props.label ? undefined : props.placeholder}
            >
              <For
                each={options()}
                fallback={
                  <li class={Sel.autocompleteNone} role="option" aria-disabled="true" aria-selected="false">
                    {t("components.ui.notFound")}
                  </li>
                }
              >
                {(option, index) => (
                  <li
                    id={optionId(index())}
                    role="option"
                    aria-selected={index() === active() ? "true" : "false"}
                    class={[Sel.selectItem, index() === active() && Sel.autocompleteOptionActive]}
                    onMouseDown={(event) => {
                      event.preventDefault()
                      pick(option)
                    }}
                    onMouseEnter={() => setActive(index())}
                  >
                    {option.label}
                  </li>
                )}
              </For>
            </ul>
          </Show>
        </div>
      </Show>
      <Show when={props.error}>
        <span class={Sel.fieldError}>{props.error}</span>
      </Show>
    </div>
  )
}

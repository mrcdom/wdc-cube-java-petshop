// The products' search box: a combobox whose list holds the suggestions the presentation offers. The text and the
// highlighted suggestion are the view's (the arrows move it; Enter applies it, or the words when none is; Escape and
// leaving the box close the list); the suggestions are asked once the typing rests.
import { For, createEffect, createSignal, createUniqueId, onCleanup, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  ProductSearchBoxEmitter,
  type ProductSearchBoxState,
} from "@root/generated/contract/presenter/restricted/products/list/search/ProductSearchBoxScope"
import type { Suggestion } from "@root/generated/contract/presenter/restricted/products/list/search/Suggestion"
import { Button } from "@root/components/ui"
import { formatNumber } from "@root/format"
import { t } from "@root/i18n"
import Sel from "./products-sel"

export type ProductSearchBoxEvents = Pick<ProductSearchBoxEmitter, "onSuggest" | "onSearch" | "onPick" | "onDismiss">

/** How long the typing rests before the suggestions are asked. */
export const SUGGEST_DELAY = 250

export function ProductSearchBoxScreen(props: { scope: ProductSearchBoxState; send: ProductSearchBoxEvents }): Element {
  const s = props.scope
  const send = props.send
  const id = createUniqueId()
  const listId = `${id}-list`
  const [text, setText] = createSignal(s.search ?? "")
  createEffect(
    () => s.search ?? "",
    (search) => {
      setText(search)
    },
  )
  let timer: ReturnType<typeof setTimeout> | undefined
  onCleanup(() => clearTimeout(timer))
  const suggestions = () => s.suggestions ?? []
  const [highlight, setHighlight] = createSignal<{ list: readonly Suggestion[]; index: number }>({ list: [], index: -1 })
  const active = () => (highlight().list === s.suggestions ? highlight().index : -1)
  const open = () => suggestions().length > 0
  const optionId = (option: Suggestion) => `${id}-${(option.id ?? "").replace(/[^a-zA-Z0-9_-]/g, "_")}`
  const move = (step: number) => {
    const count = suggestions().length
    if (count === 0) return
    const next = active() < 0 ? (step > 0 ? 0 : count - 1) : (active() + step + count) % count
    setHighlight({ list: s.suggestions ?? [], index: next })
  }
  const apply = () => {
    clearTimeout(timer)
    const option = suggestions()[active()]
    if (option) send.onPick(option.id ?? "")
    else send.onSearch(text())
  }
  return (
    <>
      <div class={[Sel.field, Sel.toolbarSearch]}>
        <label class={Sel.fieldLabel} for={id}>
          {t("products.list.search")}
        </label>
        <div class={Sel.searchBox}>
          <input
            id={id}
            class={Sel.input}
            type="search"
            role="combobox"
            autocomplete="off"
            aria-autocomplete="list"
            aria-expanded={open() ? "true" : "false"}
            aria-controls={listId}
            aria-activedescendant={suggestions()[active()] ? optionId(suggestions()[active()]!) : undefined}
            placeholder={t("products.list.searchPlaceholder")}
            value={text()}
            onInput={(event) => {
              const value = event.currentTarget.value
              setText(value)
              clearTimeout(timer)
              timer = setTimeout(() => send.onSuggest(value), SUGGEST_DELAY)
            }}
            onBlur={() => open() && send.onDismiss()}
            onKeyDown={(event: KeyboardEvent) => {
              if (event.key === "ArrowDown" || event.key === "ArrowUp") {
                if (!open()) return
                event.preventDefault()
                move(event.key === "ArrowDown" ? 1 : -1)
              } else if (event.key === "Enter") {
                event.preventDefault()
                apply()
              } else if (event.key === "Escape" && open()) {
                event.preventDefault()
                clearTimeout(timer)
                send.onDismiss()
              }
            }}
          />
          <ul id={listId} class={[Sel.popover, Sel.searchList]} role="listbox" aria-label={t("products.list.suggestions")} hidden={!open()}>
            <For each={suggestions()} keyed={(option: Suggestion) => option.id}>
              {(option, index) => (
                <li
                  id={optionId(option())}
                  role="option"
                  aria-selected={index() === active() ? "true" : "false"}
                  class={[Sel.selectItem, Sel.searchOption, index() === active() && Sel.searchOptionActive]}
                  // mousedown, not click: the input keeps the focus (its blur would close the list first)
                  onMouseDown={(event) => {
                    event.preventDefault()
                    send.onPick(option().id ?? "")
                  }}
                  onMouseEnter={() => setHighlight({ list: s.suggestions ?? [], index: index() })}
                >
                  <span class={Sel.searchValue}>{option().value}</span>
                  <span class={Sel.visuallyHidden}>, </span>
                  <span class={Sel.searchMeta}>
                    <span class={Sel.searchKind}>
                      {option().kind === "SKU" ? t("products.list.suggestionSku") : t("products.list.suggestionName")}
                    </span>
                    <span class={Sel.visuallyHidden}>, </span>
                    <span class={Sel.searchCount}>
                      {t("products.count", { count: String(option().count ?? 0), qty: formatNumber(option().count) })}
                    </span>
                  </span>
                </li>
              )}
            </For>
          </ul>
        </div>
      </div>
      <Button
        onClick={() => {
          clearTimeout(timer)
          send.onSearch(text())
        }}
      >
        {t("products.list.search")}
      </Button>
    </>
  )
}

export function ProductSearchBoxView(props: ViewProps): Element {
  return <ProductSearchBoxScreen {...bridge.bindView(props, ProductSearchBoxEmitter)} />
}

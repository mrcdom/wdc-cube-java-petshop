// The products' search box: a combobox (Kobalte's) whose list holds the suggestions the presentation offers. The
// text and the highlighted suggestion are the view's (the arrows move it; Enter applies it, or the words when none
// is; Escape and leaving the box close the list); the suggestions are asked once the typing rests.
import { Combobox } from "@kobalte/core/combobox"
import { createEffect, createUniqueId, onCleanup, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  ProductSearchBoxEmitter,
  type ProductSearchBoxState,
} from "@root/generated/contract/presenter/restricted/products/list/search/ProductSearchBoxScope"
import type { Suggestion } from "@root/generated/contract/presenter/restricted/products/list/search/Suggestion"
import { Button, ComboboxReachOf, type ComboboxReach } from "@root/components/ui"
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
  let combobox: ComboboxReach | undefined
  let text = s.search ?? ""
  /** The scope's search is being written into the field: no suggestion is asked for it. */
  let applying = false
  let timer: ReturnType<typeof setTimeout> | undefined
  onCleanup(() => clearTimeout(timer))
  createEffect(
    () => s.search ?? "",
    (search) => {
      applying = true
      combobox?.setText(search)
      applying = false
      text = search
    },
  )
  const suggestions = () => (s.suggestions ?? []) as Suggestion[]
  /** The list a suggestion was picked from: closing it after the pick dismisses nothing. */
  let pickedFrom: readonly Suggestion[] | undefined
  const dismiss = () => {
    if (suggestions().length > 0 && s.suggestions !== pickedFrom) send.onDismiss()
  }
  const search = () => {
    clearTimeout(timer)
    send.onSearch(text)
  }
  return (
    <>
      <Combobox<Suggestion>
        class={[Sel.field, Sel.toolbarSearch]}
        id={id}
        options={suggestions()}
        optionValue="id"
        optionTextValue="value"
        optionLabel="value"
        value={null}
        onChange={(option) => {
          if (!option) return
          clearTimeout(timer)
          pickedFrom = s.suggestions
          send.onPick(option.id ?? "")
        }}
        defaultFilter={() => true}
        noResetInputOnBlur
        open={suggestions().length > 0}
        onOpenChange={(isOpen) => !isOpen && dismiss()}
        onInputChange={(value) => {
          text = value
          if (applying) return
          clearTimeout(timer)
          timer = setTimeout(() => send.onSuggest(value), SUGGEST_DELAY)
        }}
        placeholder={t("products.list.searchPlaceholder")}
        sameWidth={false}
        itemComponent={(itemProps) => (
          <Combobox.Item item={itemProps.item} class={[Sel.selectItem, Sel.searchOption]}>
            <Combobox.ItemLabel class={Sel.searchValue}>{itemProps.item.rawValue.value}</Combobox.ItemLabel>
            <span class={Sel.visuallyHidden}>, </span>
            <span class={Sel.searchMeta}>
              <span class={Sel.searchKind}>
                {itemProps.item.rawValue.kind === "SKU" ? t("products.list.suggestionSku") : t("products.list.suggestionName")}
              </span>
              <span class={Sel.visuallyHidden}>, </span>
              <span class={Sel.searchCount}>
                {t("products.count", { count: String(itemProps.item.rawValue.count ?? 0), qty: formatNumber(itemProps.item.rawValue.count) })}
              </span>
            </span>
          </Combobox.Item>
        )}
      >
        <ComboboxReachOf ref={(reach) => (combobox = reach)} />
        <Combobox.Label class={Sel.fieldLabel}>{t("products.list.search")}</Combobox.Label>
        <Combobox.Control<Suggestion, "div"> class={Sel.searchBox}>
          <Combobox.Input
            class={Sel.input}
            type="search"
            onKeyDown={(event: KeyboardEvent) => {
              // Enter with no suggestion highlighted applies the words; with one, Kobalte picks it
              if (event.key === "Enter" && !combobox?.highlighted()) {
                event.preventDefault()
                search()
              } else if (event.key === "Escape") {
                clearTimeout(timer)
              }
            }}
          />
        </Combobox.Control>
        <Combobox.Portal>
          <Combobox.Content class={Sel.popover}>
            <Combobox.Listbox class={[Sel.selectListbox, Sel.searchList]} aria-label={t("products.list.suggestions")} />
          </Combobox.Content>
        </Combobox.Portal>
      </Combobox>
      <Button onClick={search}>{t("products.list.search")}</Button>
    </>
  )
}

export function ProductSearchBoxView(props: ViewProps): Element {
  return <ProductSearchBoxScreen {...bridge.bindView(props, ProductSearchBoxEmitter)} />
}

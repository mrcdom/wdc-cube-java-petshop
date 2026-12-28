// The product picker: a search by name, SKU or barcode, the products found with their price and stock, and the one
// chosen under the field (the owner keeps it: the field searches again).
import { Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  ProductPickerEmitter,
  type ProductPickerState,
} from "@root/generated/contract/component/productpicker/ProductPickerScope"
import type { ProductOption } from "@root/generated/contract/component/productpicker/ProductOption"
import { Autocomplete } from "@root/components/ui"
import { formatMoney } from "@root/format"
import { t, tm } from "@root/i18n"
import Sel from "./component-sel"

export type ProductPickerEvents = Pick<ProductPickerEmitter, "onSearch" | "onPick">

/** A product's option: "PC-00012 · Ração Adultos 3 kg · R$ 89,90 · 12 un.". */
export function productLabel(option: ProductOption): string {
  return t("components.productPicker.option", {
    sku: option.sku ?? "",
    name: option.name ?? "",
    price: formatMoney(option.price),
    stock: String(option.stock ?? 0),
  })
}

export function ProductPickerScreen(props: { scope: ProductPickerState; send: ProductPickerEvents }): Element {
  const s = props.scope
  return (
    <div class={[Sel.flexCol, Sel.gap12]}>
      <Autocomplete
        label={tm(s.caption)}
        placeholder={t("components.productPicker.placeholder")}
        options={(s.options ?? []).map((option) => ({ id: option.id ?? 0, label: productLabel(option) }))}
        searched={s.searched}
        loading={s.loading}
        onSearch={(text) => props.send.onSearch(text)}
        onPick={(id) => props.send.onPick(id)}
        onClear={() => undefined}
        readOnly={s.enabled === false}
      />
      <Show when={s.selected}>
        {(selected) => (
          <span class={Sel.fieldDescription}>
            {t("components.productPicker.chosen", { label: productLabel(selected()) })}
          </span>
        )}
      </Show>
    </div>
  )
}

export function ProductPickerView(props: ViewProps): Element {
  return <ProductPickerScreen {...bridge.bindView(props, ProductPickerEmitter)} />
}

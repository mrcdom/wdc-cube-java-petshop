// Where the screens are drawn: a section's in the store's shell, a dialog's by itself. And the components several
// screens host, as they are in them.
import type { Element } from "solid-js"
import type { MessageKey } from "@root/generated/messages"
import { CustomerPickerScreen } from "@root/views/component/CustomerPickerView"
import { PeriodPickerScreen } from "@root/views/component/PeriodPickerView"
import { ProductPickerScreen } from "@root/views/component/ProductPickerView"
import { NavItemScreen, RestrictedScreen } from "@root/views/restricted/RestrictedView"
import { Period } from "@root/generated/contract/component/periodpicker/Period"
import { recorder } from "../../support"

/** A screen as the layout's tests draw it. */
export type Screen = {
  /** How many grids it draws. */
  grids?: number
  /** Its grid has more columns than the page has width for, and scrolls sideways. */
  wide?: boolean
  view: () => Element
}

/** Takes any event: what a view sends is its other tests'. */
export const { send } = recorder<never>()

export const nothing = () => null

const SECTIONS = ["dashboard", "schedule", "customers", "pets", "pos", "sales", "cash", "services", "products", "stock", "suppliers",
  "campaigns", "reports", "breeds", "settings"]

/** A section's screen in the store's shell, its menu open: the narrowest the content gets. */
export const inShell = (screen: () => Element) => () => (
  <RestrictedScreen
    scope={{
      userName: "Ana Ribeiro",
      userInitials: "AR",
      userHue: 200,
      profileLabel: { key: "profiles.manager" },
      units: [{ id: 1, label: "São Paulo (SP)" }, { id: 3, label: "Curitiba (PR)" }],
      unitId: 1,
      menuViewIds: SECTIONS,
      contentViewId: "content",
      menuExpanded: true,
    }}
    send={send}
    draw={(id) =>
      id === "content" ? screen() : <NavItemScreen scope={{ icon: id ?? "", label: { key: `sections.${id}` as MessageKey }, current: id === "stock" }} send={send} />
    }
  />
)

export const periodPicker = () => <PeriodPickerScreen scope={{ period: Period.DAYS30, options: Object.values(Period) }} send={send} />

export const customerPicker = () => (
  <CustomerPickerScreen
    scope={{ caption: { key: "components.customerPicker.caption" }, placeholder: { key: "components.customerPicker.empty" }, options: [] }}
    send={send}
  />
)

export const productPicker = () => (
  <ProductPickerScreen scope={{ caption: { key: "components.productPicker.caption" }, options: [], enabled: true }} send={send} />
)

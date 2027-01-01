import { createStore, flush } from "solid-js"
import { afterEach, beforeEach, describe, expect, test, vi } from "vitest"
import type { PeriodPickerState } from "@root/generated/contract/component/periodpicker/PeriodPickerScope"
import type { CustomerPickerState } from "@root/generated/contract/component/customerpicker/CustomerPickerScope"
import type { ProductPickerState } from "@root/generated/contract/component/productpicker/ProductPickerScope"
import type { AddressFormState } from "@root/generated/contract/component/address/AddressFormScope"
import { type PeriodPickerEvents, PeriodPickerScreen, periodLabel } from "@root/views/component/PeriodPickerView"
import { type CustomerPickerEvents, CustomerPickerScreen } from "@root/views/component/CustomerPickerView"
import { type ProductPickerEvents, ProductPickerScreen } from "@root/views/component/ProductPickerView"
import { type AddressFormEvents, AddressFormScreen } from "@root/views/component/AddressFormView"
import { Segmented, Tree } from "@root/components/ui"
import { formatMoney } from "@root/format"
import { t } from "@root/i18n"
import { click, draw, field, recorder, type } from "./support"
import GlobalSel from "@root/global-sel"
import ComponentSel from "@root/views/component/component-sel"
import { Period } from "@root/generated/contract/component/periodpicker/Period"

const ALL_PERIODS = Object.values(Period)

describe("the period picker", () => {
  test("words each period by its name", () => {
    expect(ALL_PERIODS.map(periodLabel)).toEqual([
      t("components.period.today"),
      t("components.period.days7"),
      t("components.period.days30"),
      t("components.period.month"),
      t("components.period.days90"),
      t("components.period.months6"),
    ])
  })

  test("shows the period, and sends the one the user picks", () => {
    const { send, sent } = recorder<PeriodPickerEvents>()
    const scope: PeriodPickerState = { period: Period.DAYS30, options: ALL_PERIODS }
    const host = draw(() => <PeriodPickerScreen scope={scope} send={send} />)
    const trigger = host.querySelector("button") as HTMLButtonElement
    expect(trigger.textContent).toContain(t("components.period.days30"))
    expect(trigger.getAttribute("aria-label") ?? host.textContent).toBeTruthy()

    trigger.dispatchEvent(new PointerEvent("pointerdown", { bubbles: true, button: 0, pointerType: "mouse" }))
    flush()
    const option = [...document.querySelectorAll("[role=option]")].find(
      (candidate) => candidate.textContent === t("components.period.days7"),
    )
    option?.dispatchEvent(new PointerEvent("pointerup", { bubbles: true, button: 0, pointerType: "mouse" }))
    flush()
    expect(sent).toEqual([{ event: "onPick", args: [Period.DAYS7] }])
  })

  test("offers only the periods the owner accepts", () => {
    const { send } = recorder<PeriodPickerEvents>()
    const host = draw(() => <PeriodPickerScreen scope={{ period: Period.TODAY, options: [Period.TODAY, Period.DAYS7] }} send={send} />)
    const trigger = host.querySelector("button") as HTMLButtonElement
    trigger.dispatchEvent(new PointerEvent("pointerdown", { bubbles: true, button: 0, pointerType: "mouse" }))
    flush()
    expect([...document.querySelectorAll("[role=option]")].map((option) => option.textContent)).toEqual([
      t("components.period.today"),
      t("components.period.days7"),
    ])
  })
})

/** Picks an option of Kobalte's list as a mouse does: it selects on the pointer's release. */
function choose(option: globalThis.Element): void {
  option.dispatchEvent(new PointerEvent("pointerdown", { bubbles: true, button: 0, pointerType: "mouse" }))
  option.dispatchEvent(new PointerEvent("pointerup", { bubbles: true, button: 0, pointerType: "mouse" }))
  flush()
}

describe("the customer picker", () => {
  beforeEach(() => vi.useFakeTimers())
  afterEach(() => vi.useRealTimers())

  const EMPTY: CustomerPickerState = {
    caption: { key: "components.customerPicker.caption" },
    placeholder: { key: "components.customerPicker.empty" },
    searched: "",
    options: [],
    loading: false,
    readOnly: false,
  }

  const input = (host: HTMLElement) => host.querySelector("input[role=combobox]") as HTMLInputElement

  test("searches what is typed, once the user stops, from two letters", () => {
    const { send, sent } = recorder<CustomerPickerEvents>()
    const host = draw(() => <CustomerPickerScreen scope={EMPTY} send={send} />)
    expect(input(host).placeholder).toBe(t("components.customerPicker.empty"))

    type(input(host), "a")
    vi.advanceTimersByTime(300)
    expect(sent).toEqual([])

    type(input(host), "an")
    type(input(host), " ana ")
    vi.advanceTimersByTime(300)
    expect(sent).toEqual([{ event: "onSearch", args: ["ana"] }])
  })

  test("shows the customers found for what is typed, by name and CPF or phone, and sends the one picked", () => {
    const [scope, setScope] = createStore<CustomerPickerState>({ ...EMPTY })
    const { send, sent } = recorder<CustomerPickerEvents>()
    const host = draw(() => <CustomerPickerScreen scope={scope} send={send} />)
    type(input(host), "silva")
    setScope((s) => {
      s.searched = "silva"
      s.options = [
        { id: 7, name: "Ana Silva", cpf: "52998224725", phone: "11912345678" },
        { id: 9, name: "Bia Silva", cpf: "", phone: "11912345678" },
      ]
    })
    flush()
    // the list is portalled to the body
    const options = [...document.querySelectorAll("[role=option]")]
    expect(options.map((option) => option.textContent)).toEqual([
      "Ana Silva · 529.982.247-25",
      "Bia Silva · (11) 91234-5678",
    ])

    choose(options[1]!)
    expect(sent.at(-1)).toEqual({ event: "onPick", args: [9] })
  })

  test("a press on a suggestion leaves the focus in the field, so a dialog does not take it and close the list", () => {
    const { send } = recorder<CustomerPickerEvents>()
    const [scope, setScope] = createStore<CustomerPickerState>({ ...EMPTY })
    const host = draw(() => <CustomerPickerScreen scope={scope} send={send} />)
    type(input(host), "silva")
    setScope((s) => {
      s.searched = "silva"
      s.options = [{ id: 7, name: "Ana Silva", cpf: "" }]
    })
    flush()
    const press = new MouseEvent("mousedown", { bubbles: true, cancelable: true })
    document.querySelector("[role=option]")!.dispatchEvent(press)
    expect(press.defaultPrevented).toBe(true)
  })

  test("hides an answer for an earlier text", () => {
    const { send } = recorder<CustomerPickerEvents>()
    const scope: CustomerPickerState = { ...EMPTY, searched: "sil", options: [{ id: 7, name: "Ana Silva", cpf: "" }] }
    const host = draw(() => <CustomerPickerScreen scope={scope} send={send} />)
    type(input(host), "silva")
    expect(document.querySelectorAll("[role=option]")).toHaveLength(0)
  })

  test("shows the customer chosen, and clears the choice", () => {
    const { send, sent } = recorder<CustomerPickerEvents>()
    const scope: CustomerPickerState = { ...EMPTY, selected: { id: 7, name: "Ana Silva", cpf: "52998224725" } }
    const host = draw(() => <CustomerPickerScreen scope={scope} send={send} />)
    expect(host.querySelector(`.${GlobalSel.autocompleteChosen}`)?.textContent).toBe("Ana Silva · 529.982.247-25")
    click(host.querySelector(`[aria-label="${t("components.ui.clear")}"]`))
    expect(sent).toEqual([{ event: "onClear", args: [] }])
  })

  test("read only, the choice cannot be cleared; an error shows under the field", () => {
    const { send } = recorder<CustomerPickerEvents>()
    const scope: CustomerPickerState = {
      ...EMPTY,
      readOnly: true,
      selected: { id: 7, name: "Ana Silva", cpf: "" },
      errorMessage: { key: "components.address.streetRequired" },
    }
    const host = draw(() => <CustomerPickerScreen scope={scope} send={send} />)
    expect(host.querySelector(`.${GlobalSel.autocompleteClear}`)).toBeNull()
    expect(host.querySelector(`.${GlobalSel.fieldError}`)?.textContent).toBe(t("components.address.streetRequired"))
  })
})

describe("the product picker", () => {
  beforeEach(() => vi.useFakeTimers())
  afterEach(() => vi.useRealTimers())

  const BONE = { id: 1, sku: "PC-00001", name: "Osso Nó", price: 590, stock: 12 }

  test("words each product with its SKU, price and stock, and sends the one picked", () => {
    const [scope, setScope] = createStore<ProductPickerState>({ searched: "", options: [], enabled: true })
    const { send, sent } = recorder<ProductPickerEvents>()
    const host = draw(() => <ProductPickerScreen scope={scope} send={send} />)
    const input = host.querySelector("input[role=combobox]") as HTMLInputElement
    type(input, "osso")
    vi.advanceTimersByTime(300)
    expect(sent).toEqual([{ event: "onSearch", args: ["osso"] }])

    setScope((s) => {
      s.searched = "osso"
      s.options = [BONE]
    })
    flush()
    const option = document.querySelector("[role=option]")!
    expect(option.textContent).toBe(
      t("components.productPicker.option", { sku: "PC-00001", name: "Osso Nó", price: formatMoney(590), stock: "12" }),
    )
    choose(option)
    expect(sent.at(-1)).toEqual({ event: "onPick", args: [1] })
  })

  test("picks by the keyboard, clears what was typed, and says when nothing was found", () => {
    const [scope, setScope] = createStore<ProductPickerState>({ searched: "", options: [], enabled: true })
    const { send, sent } = recorder<ProductPickerEvents>()
    const host = draw(() => <ProductPickerScreen scope={scope} send={send} />)
    const input = host.querySelector("input[role=combobox]") as HTMLInputElement
    type(input, "xyz")
    setScope((s) => {
      s.searched = "xyz"
    })
    flush()
    expect(input.getAttribute("aria-expanded")).toBe("true")
    expect(document.querySelector("output")?.textContent).toBe(t("components.ui.notFound"))

    type(input, "osso")
    setScope((s) => {
      s.searched = "osso"
      s.options = [BONE]
    })
    flush()
    for (const key of ["ArrowDown", "Enter"]) {
      input.dispatchEvent(new KeyboardEvent("keydown", { key, bubbles: true }))
      flush()
    }
    expect(sent.at(-1)).toEqual({ event: "onPick", args: [1] })
    expect(input.value).toBe("")
    expect(input.getAttribute("aria-expanded")).toBe("false")
  })

  test("says which product is chosen; turned off, takes no search", () => {
    const { send } = recorder<ProductPickerEvents>()
    const scope: ProductPickerState = { searched: "", options: [], enabled: false, selected: BONE }
    const host = draw(() => <ProductPickerScreen scope={scope} send={send} />)
    expect(host.querySelector(`.${GlobalSel.fieldDescription}`)?.textContent).toContain("Osso Nó")
    expect((host.querySelector("input[role=combobox]") as HTMLInputElement).readOnly).toBe(true)
  })
})

describe("the address form", () => {
  const SAVED: AddressFormState = {
    cep: "01310100",
    street: "Avenida Paulista",
    number: "1000",
    complement: "apto 4",
    district: "Bela Vista",
    city: "São Paulo",
    state: "SP",
    looking: false,
    complementMax: 80,
    readOnly: false,
  }

  test("shows the address, the CEP with its hyphen, and the city the CEP gives", () => {
    const { send } = recorder<AddressFormEvents>()
    const host = draw(() => <AddressFormScreen scope={SAVED} send={send} />)
    expect(field(host, t("components.address.cep")).value).toBe("01310-100")
    expect(field(host, t("components.address.street")).value).toBe("Avenida Paulista")
    expect(field(host, t("components.address.complement", { length: "6", max: "80" })).value).toBe("apto 4")
    expect(host.querySelector(`.${ComponentSel.addressCity}`)?.textContent).toBe("São Paulo/SP")
  })

  test("sends each field as it is typed, and looks the CEP up on Enter", () => {
    const { send, sent } = recorder<AddressFormEvents>()
    const host = draw(() => <AddressFormScreen scope={SAVED} send={send} />)
    type(field(host, t("components.address.number")), "1001")
    type(field(host, t("components.address.district")), "Centro")
    const cep = field(host, t("components.address.cep"))
    type(cep, "80010-000")
    cep.dispatchEvent(new KeyboardEvent("keydown", { key: "Enter", bubbles: true }))
    flush()
    expect(sent).toEqual([
      { event: "number", args: ["1001"] },
      { event: "district", args: ["Centro"] },
      { event: "cep", args: ["80010-000"] },
      { event: "onLookup", args: [] },
    ])
  })

  test("takes what the presentation writes into a field: a CEP looked up fills the street", () => {
    const [scope, setScope] = createStore<AddressFormState>({ ...SAVED, street: "", city: "" })
    const { send } = recorder<AddressFormEvents>()
    const host = draw(() => <AddressFormScreen scope={scope} send={send} />)
    setScope((s) => {
      s.looking = true
    })
    flush()
    expect(host.querySelector(`.${ComponentSel.addressCity}`)?.textContent).toBe(t("components.address.looking"))
    setScope((s) => {
      s.looking = false
      s.street = "Rua Augusta"
      s.city = "São Paulo"
    })
    flush()
    expect(field(host, t("components.address.street")).value).toBe("Rua Augusta")
    expect(host.querySelector(`.${ComponentSel.addressCity}`)?.textContent).toBe("São Paulo/SP")
  })

  test("marks what is wrong, in the reader's language", () => {
    const { send } = recorder<AddressFormEvents>()
    const scope: AddressFormState = {
      ...SAVED,
      street: "",
      cepError: { key: "components.address.cepNotFound" },
      streetError: { key: "components.address.streetRequired" },
    }
    const host = draw(() => <AddressFormScreen scope={scope} send={send} />)
    const errors = [...host.querySelectorAll(`.${GlobalSel.fieldError}`)].map((error) => error.textContent)
    expect(errors).toContain(t("components.address.cepNotFound"))
    expect(errors).toContain(t("components.address.streetRequired"))
  })
})

describe("the kit's segmented toggle", () => {
  test("is a group of radios named by its label, the value checked; sends only a change", () => {
    const changes: string[] = []
    const host = draw(() => (
      <Segmented
        ariaLabel="View"
        options={[{ value: "CARDS", label: "Cards" }, { value: "GRID", label: "Grid" }]}
        value="CARDS"
        onChange={(value) => changes.push(value)}
      />
    ))
    const group = host.querySelector("[role=radiogroup]") as HTMLElement
    expect(group.getAttribute("aria-label")).toBe("View")
    const radios = [...group.querySelectorAll<HTMLInputElement>("input[type=radio]")]
    expect(radios.map((radio) => radio.checked)).toEqual([true, false])
    click(radios[0])
    click(radios[1])
    expect(changes).toEqual(["GRID"])
  })
})

describe("the kit's tree", () => {
  type N = { id: string; children?: N[] }
  const NODES: N[] = [
    { id: "a", children: [{ id: "a1" }, { id: "a2", children: [{ id: "a2x" }] }] },
    { id: "b" },
  ]

  function drawTree() {
    const [open, setOpen] = createStore<Record<string, boolean>>({ a: true })
    const activated: string[] = []
    const host = draw(() => (
      <Tree<N>
        label="Nodes"
        nodes={NODES}
        keyOf={(node) => node.id}
        childrenOf={(node) => node.children ?? []}
        isOpen={(node) => !!open[node.id]}
        onOpenChange={(node, value) =>
          setOpen((draft) => {
            draft[node.id] = value
          })
        }
        isSelected={(node) => node.id === "a1"}
        onActivate={(node) => activated.push(node.id)}
      >
        {(node) => <span>{node.id}</span>}
      </Tree>
    ))
    const item = (id: string) => host.querySelector<HTMLElement>(`[role=treeitem][data-key="${id}"]`)
    const press = (key: string) => {
      ;(document.activeElement as HTMLElement).dispatchEvent(new KeyboardEvent("keydown", { key, bubbles: true }))
      flush()
    }
    return { host, item, press, activated }
  }

  test("is one tab stop, on the node selected; each node says its level, place, state and selection", () => {
    const { host, item } = drawTree()
    expect(host.querySelector("[role=tree]")?.getAttribute("aria-label")).toBe("Nodes")
    expect([...host.querySelectorAll("[role=treeitem]")].filter((each) => each.getAttribute("tabindex") === "0")).toEqual([item("a1")])
    expect(item("a")?.getAttribute("aria-expanded")).toBe("true")
    expect(item("a2")?.getAttribute("aria-expanded")).toBe("false")
    expect(item("a1")?.getAttribute("aria-expanded")).toBeNull()
    expect(item("a1")?.getAttribute("aria-selected")).toBe("true")
    expect([item("a2")?.getAttribute("aria-level"), item("a2")?.getAttribute("aria-posinset"), item("a2")?.getAttribute("aria-setsize")]).toEqual(["2", "2", "2"])
    expect(item("a1")?.parentElement?.getAttribute("role")).toBe("group")
    expect(item("a2x")).toBeNull()
  })

  test("moves by the arrows, opens and enters by the right, closes and goes up by the left, Home and End", () => {
    const { item, press, activated } = drawTree()
    item("a1")!.focus()
    press("ArrowDown")
    expect(document.activeElement).toBe(item("a2"))
    press("ArrowRight")
    expect(item("a2")?.getAttribute("aria-expanded")).toBe("true")
    expect(document.activeElement).toBe(item("a2"))
    press("ArrowRight")
    expect(document.activeElement).toBe(item("a2x"))
    expect(item("a2x")?.getAttribute("tabindex")).toBe("0")
    press("ArrowLeft")
    expect(document.activeElement).toBe(item("a2"))
    press("ArrowLeft")
    expect(item("a2")?.getAttribute("aria-expanded")).toBe("false")
    press("ArrowLeft")
    expect(document.activeElement).toBe(item("a"))
    press("End")
    expect(document.activeElement).toBe(item("b"))
    press("ArrowDown")
    expect(document.activeElement).toBe(item("b"))
    press("Home")
    expect(document.activeElement).toBe(item("a"))
    press("ArrowUp")
    expect(document.activeElement).toBe(item("a"))
    press("Enter")
    press("End")
    press(" ")
    expect(activated).toEqual(["a", "b"])
  })

  test("a click activates the node; its twist opens or closes it", () => {
    const { host, item, activated } = drawTree()
    click(item("b")?.querySelector(`.${GlobalSel.treeRow}`))
    click(item("a")?.querySelector(`.${GlobalSel.treeTwist}`))
    expect(activated).toEqual(["b"])
    expect(item("a")?.getAttribute("aria-expanded")).toBe("false")
    expect(host.querySelectorAll("[role=treeitem]")).toHaveLength(2)
  })
})

import { createRoot, createStore, flush, reconcile } from "solid-js"
import { describe, expect, test } from "vitest"
import { createTyped } from "@root/components/ui"

type Form = { street?: string }

/** A field's text in a root, over a store reconciled as the bridge does (`SolidViews`). */
function field(initial: Form) {
  const [scope, setScope] = createStore<Form>(structuredClone(initial))
  const written: string[] = []
  const [value, write] = createRoot(() => createTyped(() => scope.street, (typed) => written.push(typed)))
  // mounted: the effect's first run is done before the user types
  flush()
  const input = (typed: string) => {
    write(typed)
    flush()
  }
  const host = (next: Form) => {
    setScope(reconcile(structuredClone(next)))
    flush()
  }
  return { value, input, host, written }
}

describe("a typed field", () => {
  test("shows the scope's value, keeps what is typed, and writes each keystroke", () => {
    const f = field({ street: "Rua A" })
    expect(f.value()).toBe("Rua A")
    f.input("Rua Augusta")
    expect(f.value()).toBe("Rua Augusta")
    expect(f.written).toEqual(["Rua Augusta"])
  })

  test("follows a value the presenter writes back", () => {
    const f = field({ street: "" })
    f.input("Rua Augusta, a longer text")
    f.host({ street: "Rua Augusta" })
    expect(f.value()).toBe("Rua Augusta")
  })

  test("none reads as empty", () => {
    expect(field({}).value()).toBe("")
  })

  // The view's scope does not follow the typing (the bridge's writer keeps it in the form data only), so a value
  // written back equal to the one the scope holds already changes nothing, and the view keeps what was typed: the
  // CEP cut to the same digits a second time, a draft cleared to the "" it began with. FR-34 asks the framework that
  // the writer keep the field's state too; then this one turns, and the helper goes.
  test("a write-back equal to what the scope holds already does not reach it (FR-34)", () => {
    const f = field({ street: "" })
    f.input("Rua Augusta")
    f.host({ street: "" })
    expect(f.value()).toBe("Rua Augusta")
  })
})

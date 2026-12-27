import { describe, expect, test } from "vitest"
import { VIEWS } from "@root/views/registry"

// Every emitter of the generated contract: each scope of the presentation the views can be asked to draw.
const CONTRACT = import.meta.glob<Record<string, unknown>>("../src/generated/contract/**/*.ts", { eager: true })

function contractClassIds(): string[] {
  const ids: string[] = []
  for (const module of Object.values(CONTRACT)) {
    for (const [name, value] of Object.entries(module)) {
      if (name.endsWith("Emitter") && typeof value === "function" && "CLASS_ID" in value) {
        ids.push(String((value as { CLASS_ID: string }).CLASS_ID))
      }
    }
  }
  return ids.sort()
}

describe("the views' registry", () => {
  test("has a view for every scope of the contract, and one only", () => {
    const registered = VIEWS.map((registration) => registration.emitter.CLASS_ID)
    expect(new Set(registered).size).toBe(registered.length)
    for (const id of contractClassIds()) {
      expect(registered, `no view for the scope ${id}`).toContain(id)
    }
  })
})

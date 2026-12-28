// The styles' selectors (ADR 0007, framework ADR 0122): every class a stylesheet defines is in a sel, every class a
// sel names is in a stylesheet, no kit's sel hides a global key, and the sources name classes only through the sels.
import { compile } from "sass"
import { describe, expect, test } from "vitest"
import GlobalSel from "@root/global-sel"

// the classes others put on the page: the rich editor's placeholder (Tiptap)
const EXTERNAL = new Set(["is-editor-empty"])

const raw = (files: Record<string, unknown>) => files as Record<string, string>
// their paths only: Sass reads them (the test's own build would hand their text over empty)
const stylesheets = Object.keys(import.meta.glob("../src/**/*.scss")).map((file) => new URL(file, import.meta.url).pathname)
const sources = raw(
  import.meta.glob(["../src/**/*.ts", "../src/**/*.tsx", "!../src/**/*-sel.ts", "!../src/generated/**"], {
    query: "?raw",
    import: "default",
    eager: true,
  }),
)
const sels = import.meta.glob<{ default: Record<string, string> }>("../src/**/*-sel.ts", { eager: true })

/** The classes in a stylesheet's selectors, compiled (the declarations and the at-rules' preludes left out). */
function classesOf(css: string): string[] {
  const preludes = [...css.replace(/\/\*[\s\S]*?\*\//g, "").matchAll(/(?:^|[{};])\s*([^{};@]+)\{/g)].map((m) => m[1]!)
  return preludes.flatMap((prelude) =>
    [...prelude.replace(/\[[^\]]*\]/g, "").matchAll(/\.(-?[_a-zA-Z][\w-]*)/g)].map((m) => m[1]!),
  )
}

const defined = new Set(
  stylesheets.filter((file) => !file.split("/").pop()!.startsWith("_")).flatMap((file) => classesOf(compile(file).css)),
)
const named = new Map<string, string>()
for (const [file, module] of Object.entries(sels)) {
  for (const value of Object.values(module.default)) named.set(value, file)
}

describe("the styles' selectors", () => {
  test("every class of the stylesheets is in a sel", () => {
    const missing = [...defined].filter((name) => !named.has(name) && !EXTERNAL.has(name))
    expect(missing).toEqual([])
  })

  test("every class of a sel is in a stylesheet", () => {
    const missing = [...named.keys()].filter((name) => !defined.has(name))
    expect(missing).toEqual([])
  })

  // a module's sel cannot (moduleSel makes it a type error); the kit's, which GlobalSel spreads, could hide each other
  test("no kit's sel hides another's key, nor the page's", () => {
    const global = GlobalSel as Record<string, string>
    const kits = Object.entries(sels).filter(([file]) => file.includes("/components/ui/"))
    const taken = kits.flatMap(([file, module]) =>
      Object.entries(module.default)
        .filter(([key, value]) => key in global && global[key] !== value)
        .map(([key]) => `${file}: ${key}`),
    )
    expect(taken).toEqual([])
  })

  test("the sources name classes only through the sels, and only the sels load the stylesheets", () => {
    const offending = Object.entries(sources).flatMap(([file, text]) => [
      ...[...text.matchAll(/["'`](ps-[a-z][\w-]*)/g)].map((m) => `${file}: ${m[1]}`),
      ...[...text.matchAll(/^import\s+["'][^"']+\.s?css["']/gm)].map((m) => `${file}: ${m[0]}`),
    ])
    expect(offending).toEqual([])
  })
})

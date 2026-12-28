// The tests' fixtures: the texts in the test's language, and the pet shop on its page; a page that throws fails the
// test.
import { test as base, expect } from "@playwright/test"
import { App } from "./app"
import { Texts } from "./texts"

type Fixtures = { texts: Texts; app: App }

export const test = base.extend<Fixtures>({
  texts: async ({ locale }, use) => {
    await use(await Texts.of(locale ?? "en-US"))
  },

  app: async ({ page, texts }, use) => {
    const url = process.env["PETSHOP_E2E_URL"]
    if (!url) throw new Error("PETSHOP_E2E_URL is not set: the global setup starts the server")
    const errors: string[] = []
    page.on("pageerror", (error) => errors.push(error.stack ?? error.message))
    await use(new App(page, texts, url))
    expect(errors, "uncaught errors in the page").toEqual([])
  },
})

export { expect }

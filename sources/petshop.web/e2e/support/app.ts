// The pet shop as a user goes through it: the sign-in, the menu, a section's title and total.
import { expect, type Locator, type Page } from "@playwright/test"
import type { MessageKey, Texts } from "./texts"

export type Section =
  | "dashboard"
  | "schedule"
  | "customers"
  | "pets"
  | "pos"
  | "sales"
  | "cash"
  | "services"
  | "products"
  | "stock"
  | "suppliers"
  | "campaigns"
  | "reports"
  | "breeds"
  | "settings"

export class App {
  constructor(
    readonly page: Page,
    readonly texts: Texts,
    private readonly url: string,
  ) {}

  /** The page's main region (the sign-in, or the section's body). */
  get main(): Locator {
    return this.page.getByRole("main")
  }

  /** The section's title. */
  get title(): Locator {
    return this.main.getByRole("heading", { level: 1 })
  }

  /** The line below the title (the lists' totals). */
  get subtitle(): Locator {
    return this.title.locator("xpath=following-sibling::p[1]")
  }

  /** The list's total, from the line below the title, once it is written. */
  async total(): Promise<number> {
    let total = NaN
    await expect(async () => {
      const written = (await this.subtitle.innerText()).split("·")[0]!
      expect(written).toMatch(/\d/)
      total = this.texts.parseNumber(written)
    }).toPass()
    return total
  }

  /** Opens the page, at the sign-in. */
  async open(): Promise<void> {
    await this.page.goto(this.url)
    await expect(this.page.getByRole("button", { name: this.texts.t("account.signIn") })).toBeVisible()
  }

  /** Opens the page and signs in; waits for the shell and its first section (the dashboard). */
  async signIn(login = "ana", password = "petshop"): Promise<void> {
    await this.open()
    const { t } = this.texts
    await this.page.getByRole("textbox", { name: t("account.user") }).fill(login)
    await this.page.getByRole("textbox", { name: t("account.password") }).fill(password)
    await this.page.getByRole("button", { name: t("account.signIn") }).click()
    await expect(this.page.getByRole("navigation", { name: t("shell.sections") })).toBeVisible()
    await expect(this.title).toHaveText(t("dashboard.title"))
  }

  /** Goes to a section through the menu and waits for its title. */
  async section(section: Section, title: string | RegExp = this.texts.t(`sections.${section}` as MessageKey)): Promise<void> {
    const { t } = this.texts
    await this.page
      .getByRole("navigation", { name: t("shell.sections") })
      .getByRole("link", { name: t(`sections.${section}` as MessageKey), exact: true })
      .click()
    await expect(this.title).toHaveText(title)
  }
}

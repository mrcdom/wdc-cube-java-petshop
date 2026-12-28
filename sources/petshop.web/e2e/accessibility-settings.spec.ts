import { expect, test } from "./support/fixtures"
import { expectAccessible, inEachTheme } from "./support/axe"
import { dataRows, settled } from "./support/grid"
import type { MessageKey } from "./support/texts"

inEachTheme(() => {
  test.beforeEach(async ({ app }) => {
    await app.signIn()
  })

  test("settings: every section and a user", async ({ app, page, texts }) => {
    const { t } = texts
    await app.section("settings")
    const sections = app.main.getByRole("navigation", { name: t("settings.sectionsAria") })
    await expect(app.main.getByRole("textbox", { name: t("settings.unit.name") })).toBeVisible()
    await expectAccessible(page)

    await sections.getByRole("button", { name: new RegExp(t("settings.section.hours.label")) }).click()
    await expect(app.main.getByText(t("settings.hours.title"))).toBeVisible()
    await expectAccessible(page)

    await sections.getByRole("button", { name: new RegExp(t("settings.section.users.label")) }).click()
    const users = app.main.getByRole("table", { name: t("settings.users.aria") })
    await settled(users)
    await expectAccessible(page)
    await dataRows(users).first().click()
    const user = page.getByRole("dialog", { name: texts.startingWith("settings.user.title", { name: "" }) })
    await expect(user.getByRole("textbox", { name: t("settings.user.name"), exact: true })).toBeVisible()
    await expectAccessible(page)
    await page.keyboard.press("Escape")
    await expect(user).toBeHidden()

    await sections.getByRole("button", { name: new RegExp(t("settings.section.appearance.label")) }).click()
    await expect(app.main.getByRole("button", { name: t("settings.appearance.apply") })).toBeVisible()
    await expectAccessible(page)

  })

  test("the shell: the unit picker open and every page of the tour", async ({ page, texts }) => {
    const { t } = texts
    await page
      .getByRole("banner")
      .getByRole("button", { name: new RegExp(`^${t("shell.unit")} `) })
      .click()
    await expect(page.getByRole("listbox")).toBeVisible()
    await expectAccessible(page)
    await page.keyboard.press("Escape")

    await page
      .getByRole("banner")
      .getByRole("button", { name: t("shell.tour") })
      .click()
    const tour = page.getByRole("dialog", { name: t("tour.title") })
    for (let n = 1; n <= 6; n++) {
      await expect(tour.getByRole("heading", { name: t(`tour.p${n}.title` as MessageKey) })).toBeVisible()
      await expectAccessible(page)
      if (n < 6) await tour.getByRole("button", { name: t("tour.next") }).click()
    }
  })
})

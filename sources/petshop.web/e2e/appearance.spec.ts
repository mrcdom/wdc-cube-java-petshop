import { expect, test } from "./support/fixtures"
import { Texts } from "./support/texts"

test("the appearance chosen is applied, and a new language reloads the page in it", async ({ app, page, texts }) => {
  const { t } = texts
  await app.signIn()
  await app.section("settings")
  await app.main.getByRole("navigation", { name: t("settings.sectionsAria") }).getByRole("button", { name: t("settings.section.appearance.label") }).click()
  const pick = async (label: string, option: string) => {
    await app.main.getByRole("button", { name: new RegExp(`^${label}`) }).click()
    await page.getByRole("option", { name: option }).click()
  }
  await pick(t("settings.appearance.theme"), t("appearance.theme.dark"))
  await pick(t("settings.appearance.locale"), "Italiano")
  await app.main.getByRole("button", { name: t("settings.appearance.apply") }).click()

  // the page comes back in Italian, dark, on the same screen
  const italian = await Texts.of("it-IT")
  await expect(app.title).toHaveText(italian.t("sections.settings"))
  await expect(page.locator("html")).toHaveAttribute("lang", "it-IT")
  await expect(page.locator("html")).toHaveAttribute("data-theme", "dark")

  // and back to the default: the browser's language, the light theme
  await app.main.getByRole("button", { name: italian.t("settings.appearance.reset") }).click()
  await expect(app.title).toHaveText(t("sections.settings"))
  await expect(page.locator("html")).toHaveAttribute("data-theme", "light")
})

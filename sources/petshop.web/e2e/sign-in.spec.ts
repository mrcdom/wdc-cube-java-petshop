import { expect, test } from "./support/fixtures"

for (const locale of ["pt-BR", "en-US", "it-IT"]) {
  test.describe(locale, () => {
    test.use({ locale })

    test("ana signs in with the demo password and lands on the dashboard", async ({ app, page, texts }) => {
      const { t } = texts
      await app.signIn("ana", "petshop")
      await expect(page.getByRole("banner")).toContainText(`Ana Ribeiro · ${t("profiles.manager")}`)
      await expect(page.getByRole("button", { name: t("shell.signOut") })).toBeVisible()
      await expect(app.main.getByRole("heading", { level: 2, name: t("dashboard.cards.schedule") })).toBeVisible()
    })

    test("a wrong password is refused and keeps the sign-in", async ({ app, page, texts }) => {
      const { t } = texts
      await app.open()
      await page.getByRole("textbox", { name: t("account.user") }).fill("ana")
      await page.getByRole("textbox", { name: t("account.password") }).fill("wrong")
      await page.getByRole("button", { name: t("account.signIn") }).click()
      await expect(page.getByRole("alert")).toBeVisible()
      await expect(page.getByRole("navigation", { name: t("shell.sections") })).toHaveCount(0)
    })

    test("signing out goes back to the sign-in", async ({ app, page, texts }) => {
      const { t } = texts
      await app.signIn()
      await page.getByRole("button", { name: t("shell.signOut") }).click()
      await expect(page.getByRole("button", { name: t("account.signIn") })).toBeVisible()
    })
  })
}

test("a reload keeps the user signed in, on the same screen", async ({ app, page, texts }) => {
  await app.signIn()
  await app.section("campaigns")
  await page.reload()
  await expect(app.title).toHaveText(texts.t("sections.campaigns"))
})

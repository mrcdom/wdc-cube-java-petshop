// The accessibility checks: axe's WCAG 2.1 AA rules over the screen as drawn, in each theme.
import AxeBuilder from "@axe-core/playwright"
import type { Page } from "@playwright/test"
import { expect, test } from "./fixtures"

const WCAG_21_AA = ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"]

export const THEMES = ["light", "dark"] as const

/** Where the presentation keeps the reader's appearance (src/appearance.ts). */
const APPEARANCE_KEY = "~ps:petshop.appearance"

/** The violations on the screen, once its loads and animations are over: one line each. */
export async function violations(page: Page): Promise<string[]> {
  await expect(page.locator('[aria-busy="true"]')).toHaveCount(0)
  await page.waitForFunction(() => document.getAnimations().every((animation) => animation.playState !== "running"))
  const results = await new AxeBuilder({ page }).withTags(WCAG_21_AA).analyze()
  return results.violations.flatMap((violation) =>
    violation.nodes.map((node) => `${violation.id} (${violation.impact}) ${node.target.join(" ")}: ${node.failureSummary?.replace(/\s+/g, " ")}`),
  )
}

export async function expectAccessible(page: Page): Promise<void> {
  expect(await violations(page)).toEqual([])
}

/** The tests of `body`, once in each theme. */
export function inEachTheme(body: () => void): void {
  for (const theme of THEMES) {
    test.describe(`${theme} theme`, () => {
      test.beforeEach(async ({ page }) => {
        // the reader's choice, as the presentation keeps it (the light one is the default: nothing kept)
        if (theme !== "light") {
          await page.addInitScript(([key, value]) => localStorage.setItem(key!, value!), [APPEARANCE_KEY, `theme=${theme}`])
        }
      })

      test.afterEach(async ({ page }) => {
        // the screen checked was drawn in the theme
        await expect(page.locator("html")).toHaveAttribute("data-theme", theme)
      })

      body()
    })
  }
}

// The pickers with counts (a status, a store, a species): their options and what choosing one does.
import { expect, type Locator, type Page } from "@playwright/test"
import { trailingCount } from "./grid"
import type { Texts } from "./texts"

export const literal = (text: string): string => text.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")

/** The picker whose name starts with its label (the value it shows follows). */
export function picker(scope: Locator | Page, label: string): Locator {
  return scope.getByRole("button", { name: new RegExp(`^${literal(label)} .`) })
}

async function open(page: Page, trigger: Locator): Promise<Locator> {
  const list = page.getByRole("listbox")
  await expect(trigger).toHaveText(/\(\d/)
  await expect(async () => {
    if (!(await list.isVisible())) await trigger.click()
    await expect(list).toBeVisible({ timeout: 1_000 })
  }).toPass()
  return list
}

/** The options, with their counts; the list closed again. */
export async function pickerOptions(page: Page, trigger: Locator, texts: Texts): Promise<{ name: string; count: number }[]> {
  const list = await open(page, trigger)
  const names = await list.getByRole("option").allInnerTexts()
  await page.keyboard.press("Escape")
  await expect(list).toBeHidden()
  return names.map((name) => ({ name: name.trim(), count: trailingCount(texts, name.trim()) }))
}

/** Chooses the option of the label; gives back its count. */
export async function choose(page: Page, trigger: Locator, label: string, texts: Texts): Promise<number> {
  const list = await open(page, trigger)
  const option = list.getByRole("option", { name: new RegExp(`^${literal(label)} \\(`) })
  const count = trailingCount(texts, (await option.innerText()).trim())
  await option.click()
  await expect(trigger).toContainText(label)
  return count
}

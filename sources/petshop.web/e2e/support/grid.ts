// The data grids: their rows and cells, and the end of their loads.
import { expect, type Locator } from "@playwright/test"
import type { Texts } from "./texts"

/** The data rows (not the header). */
export function dataRows(table: Locator): Locator {
  return table.getByRole("row").filter({ hasNot: table.page().getByRole("columnheader") })
}

/** A column's texts, a row each. */
export async function columnTexts(table: Locator, index: number): Promise<string[]> {
  const rows = await dataRows(table).all()
  return Promise.all(rows.map(async (row) => (await row.getByRole("cell").nth(index).innerText()).trim()))
}

/** The grid's load is over. */
export async function settled(table: Locator): Promise<void> {
  await expect(table).toHaveAttribute("aria-busy", "false")
}

/** The count at the end of a name (`Dogs (1,204)`, `#natural 37`). */
export function trailingCount(texts: Texts, name: string): number {
  const match = /([\d.,\s]+)\)?\s*$/.exec(name)
  if (!match) throw new Error(`No count at the end of “${name}”`)
  return texts.parseNumber(match[1]!)
}

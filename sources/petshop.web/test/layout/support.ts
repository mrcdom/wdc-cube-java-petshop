// What the layout's tests share: the font, and the measure of a text against the box that shows it.
import { expect } from "vitest"
import interUrl from "@fontsource-variable/inter/files/inter-latin-wght-normal.woff2?url"
import { LANGUAGE, LANGUAGE_LOADED } from "@root/i18n"

/**
 * Loads the page's language and Inter, the first of the design tokens' fonts. Without it each system would measure its
 * own: the widths would be one thing on a Mac and another on the CI.
 */
export async function ready(): Promise<void> {
  const inter = await new FontFace("Inter", `url(${interUrl})`, { weight: "100 900" }).load()
  document.fonts.add(inter)
  await LANGUAGE_LOADED
  expect(LANGUAGE, "the page's language").toBe(navigator.language)
  expect(innerWidth, "the page's width").toBe(1440)
}

/**
 * How many pixels of `box`'s text are cut at its sides. The text is measured itself: a text aligned to the right
 * overflows to the left, which `scrollWidth` does not count.
 */
export function cropped(box: Element): number {
  const range = document.createRange()
  range.selectNodeContents(box)
  const text = range.getBoundingClientRect()
  if (!text.width) return 0
  const shown = box.getBoundingClientRect()
  return Math.max(0, Math.ceil(shown.left - text.left), Math.ceil(text.right - shown.right))
}

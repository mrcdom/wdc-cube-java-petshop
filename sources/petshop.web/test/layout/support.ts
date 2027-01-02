// What the layout's tests share: the font, and the measure of a text against the box that shows it.
import { expect } from "vitest"
import interExtraUrl from "@fontsource-variable/inter/files/inter-extra-wght-normal.woff2?url"
import interUrl from "@fontsource-variable/inter/files/inter-latin-wght-normal.woff2?url"
import { LANGUAGE, LANGUAGE_LOADED } from "@root/i18n"

/**
 * Loads the page's language and Inter, the first of the design tokens' fonts. Without it each system would measure its
 * own: the widths would be one thing on a Mac and another on the CI. The symbols (a grid's "↕") are in a file apart.
 */
export async function ready(): Promise<void> {
  // the later one added is looked in first, and has some spaces of its own: the letters' goes last
  for (const url of [interExtraUrl, interUrl]) {
    document.fonts.add(await new FontFace("Inter", `url(${url})`, { weight: "100 900" }).load())
  }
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

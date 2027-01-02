// What the layout's tests share: the font, and the measure of a text against the box that shows it.
import { expect } from "vitest"
import interExtraUrl from "@fontsource-variable/inter/files/inter-extra-wght-normal.woff2?url"
import interUrl from "@fontsource-variable/inter/files/inter-latin-wght-normal.woff2?url"
import GlobalSel from "@root/global-sel"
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

const px = (edge: number) => Math.ceil(edge - 0.5)

/** What of `text` falls outside `box`, in pixels: at its sides, or also above and below. */
function outside(text: DOMRect, box: DOMRect, upright: boolean): number {
  const sides = Math.max(px(box.left - text.left), px(text.right - box.right))
  return Math.max(0, sides, upright ? Math.max(px(box.top - text.top), px(text.bottom - box.bottom)) : 0)
}

/** The box of an element that shows what is in it, without its borders. */
function inner(element: Element): DOMRect {
  const box = element.getBoundingClientRect()
  const scale = element instanceof HTMLElement && element.offsetWidth ? box.width / element.offsetWidth : 1
  return new DOMRect(box.left + element.clientLeft * scale, box.top + element.clientTop * scale, element.clientWidth * scale, element.clientHeight * scale)
}

/** Whether a text is there for a screen reader alone: a class, or a style of its own, that clips it all. */
const onlyHeard = (element: Element) => !!element.closest(".visually-hidden") || getComputedStyle(element).clipPath === "inset(50%)"

/**
 * What is cut of the texts in `element`, worded (`"Discount (R$)": 6 px`); nothing when they are whole. Each text is
 * measured itself (a text aligned to the right overflows to the left, which `scrollWidth` does not count), against:
 *
 * - `element`'s own box, which it would spill out of;
 * - each box around it that hides what overflows. One that scrolls sideways counts too: a control out of sight is no
 *   better for a scroll bar. What scrolls up and down does not, nor does a grid, whose width is a test of its own;
 * - the page's width.
 */
export function cropped(element: Element): string | undefined {
  const texts = document.createTreeWalker(element, NodeFilter.SHOW_TEXT)
  let worst = 0
  let which = ""
  for (let node = texts.nextNode(); node; node = texts.nextNode()) {
    const parent = node.parentElement
    if (!node.textContent?.trim() || !parent?.checkVisibility() || onlyHeard(parent)) continue
    const range = document.createRange()
    range.selectNodeContents(node)
    const text = range.getBoundingClientRect()
    let cut = outside(text, element.getBoundingClientRect(), true)
    let box: Element | null = parent
    for (; box && !box.matches(`.${GlobalSel.gridScroll}`); box = box.parentElement) {
      const { overflowX, overflowY } = getComputedStyle(box)
      if (overflowX !== "visible") cut = Math.max(cut, outside(text, inner(box), overflowY === "hidden" || overflowY === "clip"))
    }
    if (!box) cut = Math.max(cut, px(-text.left), px(text.right - innerWidth))
    if (cut > worst) {
      worst = cut
      which = node.textContent.trim()
    }
  }
  return worst ? `"${which}": ${worst} px` : undefined
}

/** The text of `element` when it takes more than one line. */
export function wrapped(element: Element): string | undefined {
  const range = document.createRange()
  for (const text of [...element.childNodes].filter((node) => node.nodeType === Node.TEXT_NODE && node.textContent?.trim())) {
    range.selectNodeContents(text)
    if (new Set([...range.getClientRects()].map((line) => Math.round(line.top))).size > 1) return text.textContent ?? ""
  }
  return undefined
}

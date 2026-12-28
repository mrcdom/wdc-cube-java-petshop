// The design tokens' contrast (WCAG 2.1, 1.4.3): each text color on each background the views put it on, in the light
// theme and in the dark one, at 4.5:1 at least. The colors are the tokens', so this holds for every screen, those no
// test draws too; the views' tests check the rest of what axe asks (support.tsx).
import { describe, expect, test } from "vitest"
import css from "@root/styles/generated/tokens.css?raw"

/** A theme's colors: the light ones, and the dark theme's over them. */
function colorsOf(selector: ":root" | '[data-theme="dark"]'): Map<string, string> {
  const block = (name: string) => {
    const start = css.indexOf(`${name} {`)
    return start < 0 ? "" : css.slice(start, css.indexOf("}", start))
  }
  const colors = new Map<string, string>()
  for (const body of selector === ":root" ? [block(":root")] : [block(":root"), block(selector)]) {
    for (const [, name, value] of body.matchAll(/--petshop-color-([a-z0-9-]+):\s*(#[0-9a-f]{6})/g)) colors.set(name!, value!)
  }
  return colors
}

/** The relative luminance of a `#rrggbb`. */
function luminance(hex: string): number {
  const channel = (offset: number) => {
    const value = parseInt(hex.slice(offset, offset + 2), 16) / 255
    return value <= 0.03928 ? value / 12.92 : ((value + 0.055) / 1.055) ** 2.4
  }
  return 0.2126 * channel(1) + 0.7152 * channel(3) + 0.0722 * channel(5)
}

function contrast(a: string, b: string): number {
  const [light, dark] = [luminance(a), luminance(b)].sort((x, y) => y - x)
  return (light! + 0.05) / (dark! + 0.05)
}

/** Each text color and the backgrounds the views write it on. */
const TEXT_ON: Record<string, string[]> = {
  // the text, on the page, the cards and the wells
  ink: ["surface", "surface2", "surface3"],
  "ink-soft": ["surface", "surface2", "surface3"],
  "ink-mute": ["surface", "surface2", "surface3"],
  // links and ghost buttons; the brand's badge and the menu's item; the tree's selected row
  "brand-700": ["surface", "surface2"],
  "brand-800": ["brand-100"],
  "brand-900": ["brand-100"],
  // a filled button's text
  "on-fill": ["brand-700", "danger"],
  // the tones, on their badges and notices, and on a card
  ok: ["ok-bg", "surface"],
  warn: ["warn-bg", "surface"],
  danger: ["danger-bg", "surface"],
  info: ["info-bg", "surface"],
}

describe.each([
  ["light", ":root"],
  ["dark", '[data-theme="dark"]'],
] as const)("the %s theme's contrast", (_theme, selector) => {
  const colors = colorsOf(selector)
  const pairs = Object.entries(TEXT_ON).flatMap(([text, backgrounds]) => backgrounds.map((background) => [text, background] as const))

  test.each(pairs)("%s on %s, at 4.5:1 at least", (text, background) => {
    const foreground = colors.get(text)
    const behind = colors.get(background)
    expect(foreground, `--petshop-color-${text}`).toBeDefined()
    expect(behind, `--petshop-color-${background}`).toBeDefined()
    expect(contrast(foreground!, behind!)).toBeGreaterThanOrEqual(4.5)
  })
})

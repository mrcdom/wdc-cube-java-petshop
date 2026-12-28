// The reader's appearance, applied: the presentation decides and keeps it in the browser (Appearances, the root
// scope's `appearance`); here it becomes the document's attributes and variables (`data-theme`, `data-density`, the
// font). "The system's" theme follows `prefers-color-scheme` while it is chosen. The language is the page's from its
// start: a new one reloads the page, once the browser holds it.
import type { Appearance } from "@root/generated/contract/presenter/Appearance"
import { Density } from "@root/generated/contract/Density"
import { FontFamily } from "@root/generated/contract/FontFamily"
import { Theme } from "@root/generated/contract/Theme"

/** Where the presentation keeps it: the bridge's namespace (`~ps:`) and `StorageKeys.APPEARANCE`. */
export const APPEARANCE_KEY = "~ps:petshop.appearance"

/** The families besides the theme's. */
export const FONT_FAMILIES: Partial<Record<FontFamily, string>> = {
  [FontFamily.ARIAL]: "Arial, Helvetica, sans-serif",
  [FontFamily.VERDANA]: "Verdana, Geneva, sans-serif",
  [FontFamily.GEORGIA]: "Georgia, serif",
  [FontFamily.TREBUCHET]: '"Trebuchet MS", sans-serif',
}

// The codes the store holds (Appearances' `code()`), which the page reads before the host answers.
const THEMES: Record<string, Theme> = { light: Theme.LIGHT, dark: Theme.DARK, system: Theme.SYSTEM }
const DENSITIES: Record<string, Density> = { comfortable: Density.COMFORTABLE, compact: Density.COMPACT }
const FAMILIES: Record<string, FontFamily> = {
  theme: FontFamily.THEME,
  arial: FontFamily.ARIAL,
  verdana: FontFamily.VERDANA,
  georgia: FontFamily.GEORGIA,
  trebuchet: FontFamily.TREBUCHET,
}

/** The one kept in the browser, as the presentation wrote it (`theme=dark;…;language=it-IT`); absent: none. */
export function storedAppearance(): Appearance | undefined {
  let text: string | null = null
  try {
    text = typeof localStorage !== "undefined" ? localStorage.getItem(APPEARANCE_KEY) : null
  } catch {
    // a browser that keeps nothing: the default
  }
  if (!text) return undefined
  const appearance: Appearance = {}
  for (const part of text.split(";")) {
    const [key, value] = part.split("=", 2).map((each) => each.trim())
    if (!value) continue
    if (key === "theme") appearance.theme = THEMES[value]
    else if (key === "density") appearance.density = DENSITIES[value]
    else if (key === "size") appearance.fontSize = Number(value) || 0
    else if (key === "family") appearance.fontFamily = FAMILIES[value]
    else if (key === "language") appearance.language = value
  }
  return appearance
}

const dark = typeof matchMedia !== "undefined" ? matchMedia("(prefers-color-scheme: dark)") : undefined
let current: Appearance | undefined
let reloading = false

function paint(): void {
  const a = current
  if (!a) return
  const root = document.documentElement
  const isDark = a.theme === Theme.DARK || (a.theme === Theme.SYSTEM && !!dark?.matches)
  root.dataset["theme"] = isDark ? "dark" : "light"
  if (a.density === Density.COMPACT) root.dataset["density"] = "compact"
  else delete root.dataset["density"]
  if (a.fontSize) root.style.setProperty("--font-size", `${a.fontSize}px`)
  else root.style.removeProperty("--font-size")
  const family = a.fontFamily ? FONT_FAMILIES[a.fontFamily] : undefined
  if (family) root.style.setProperty("--font", family)
  else root.style.removeProperty("--font")
}

/**
 * Applies it. `language` is the one it asks for (its own, else the browser's), and `pageLanguage` the page's: when
 * they differ, the page reloads, as soon as the browser holds the new choice (the host's storage arrives after its
 * scopes).
 */
export function applyAppearance(appearance: Appearance, language: string, pageLanguage: string): void {
  current = appearance
  paint()
  if (language === pageLanguage || reloading) return
  reloading = true
  const wanted = appearance.language
  let tries = 0
  const wait = () => {
    if (storedAppearance()?.language === wanted || ++tries > 40) location.reload()
    else setTimeout(wait, 50)
  }
  wait()
}

/** At the start: the kept one, before the host answers (no flash of the default), and the system's theme followed. */
export function startAppearance(): void {
  dark?.addEventListener("change", paint)
  const stored = storedAppearance()
  if (stored) {
    current = stored
    paint()
  }
}

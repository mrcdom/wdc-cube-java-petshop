// The texts of the catalog in the shell's language.
import {
  type Language,
  type Message,
  type MessageArg,
  type MessageKey,
  languageOf,
  loadLanguage,
  text,
  translate,
} from "@root/generated/messages"
import { storedAppearance } from "@root/appearance"
import type { Message as WireMessage } from "@root/generated/contract/br/com/wdc/petshop/i18n/Message"

/** The browser's language. */
export const BROWSER_LANGUAGE: Language = languageOf(typeof navigator !== "undefined" ? navigator.language : undefined)

/**
 * The shell's language, at startup: the one the reader chose (their appearance, kept in the browser), else the
 * browser's. The server reads the same one through the bridge's locale.
 */
export const LANGUAGE: Language = storedAppearance()?.language ? languageOf(storedAppearance()?.language) : BROWSER_LANGUAGE

/** The shell's language's texts: the shell draws after they come (the default language's are always here). */
export const LANGUAGE_LOADED: Promise<void> = loadLanguage(LANGUAGE)

/** The text of a catalog key in the shell's language. */
export function t(key: MessageKey, args?: Record<string, MessageArg>): string {
  return text(LANGUAGE, key, args)
}

/** A piece of a catalog text: in bold where the catalog marks it with `<b>…</b>`. */
export interface TextSegment {
  text: string
  bold: boolean
}

/**
 * The text of a catalog key whose translation marks words in bold (`<b>…</b>`), in pieces a view draws as nodes
 * (never as HTML): an argument always stays text, so whatever it holds never becomes markup.
 */
export function tMarked(key: MessageKey, args: Record<string, string> = {}): TextSegment[] {
  const values = Object.values(args)
  // each argument goes in as a slot of private-use characters, filled in after the marks are read
  const slots = Object.fromEntries(Object.keys(args).map((name, i) => [name, `${i}`]))
  const fill = (part: string) => part.replace(/(\d+)/g, (_, i: string) => values[Number(i)] ?? "")
  return t(key, slots)
    .split(/(<b>[\s\S]*?<\/b>)/)
    .filter((part) => part !== "")
    .map((part) =>
      part.startsWith("<b>") && part.endsWith("</b>")
        ? { text: fill(part.slice(3, -4)), bold: true }
        : { text: fill(part), bold: false },
    )
}

/**
 * A code as a segment of a catalog key, by the pet shop's rule: the enum's name the wire carries, or a code of the
 * domain, in camelCase (IN_PROGRESS → inProgress, MEDICAL_NOTES → medicalNotes, DAYS7 → days7).
 */
export function segmentOf(code: string): string {
  return code.toLowerCase().replace(/_([a-z0-9])/g, (_, letter: string) => letter.toUpperCase())
}

/** The text of `key`, or `fallback` when the catalog has none. */
export function textOr(key: string, fallback: string): string {
  const found = t(key as MessageKey)
  return found === key ? fallback : found
}

/**
 * The word of a code: the text of `prefix.<its segment>` (segmentOf), or the code itself when the catalog has none;
 * empty for no code.
 */
export function wordOf(prefix: string, code: string | undefined): string {
  return code ? textOr(`${prefix}.${segmentOf(code)}`, code) : ""
}

/** The text of a message from the presentation (`{key, args}` on the wire); empty for none. */
export function tm(message: Message | WireMessage | null | undefined): string {
  return message ? translate(LANGUAGE, message as Message) : ""
}

export type { Message, MessageArg, MessageKey }

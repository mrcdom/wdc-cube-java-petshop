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

/**
 * A code as a segment of a catalog key, by the pet shop's rule: the enum's name the wire carries, or a code of the
 * domain, in camelCase (IN_PROGRESS → inProgress, MEDICAL_NOTES → medicalNotes, DAYS7 → days7).
 */
export function segmentOf(code: string): string {
  return code.toLowerCase().replace(/_([a-z0-9])/g, (_, letter: string) => letter.toUpperCase())
}

/** The text of a message from the presentation (`{key, args}` on the wire); empty for none. */
export function tm(message: Message | WireMessage | null | undefined): string {
  return message ? translate(LANGUAGE, message as Message) : ""
}

export type { Message, MessageArg, MessageKey }

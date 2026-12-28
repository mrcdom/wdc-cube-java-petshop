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
import type { Message as WireMessage } from "@root/generated/contract/br/com/wdc/petshop/i18n/Message"

/** The shell's language, from the browser at startup; the server reads the same one through the bridge's locale. */
export const LANGUAGE: Language = languageOf(typeof navigator !== "undefined" ? navigator.language : undefined)

/** The shell's language's texts: the shell draws after they come (the default language's are always here). */
export const LANGUAGE_LOADED: Promise<void> = loadLanguage(LANGUAGE)

/** The text of a catalog key in the shell's language. */
export function t(key: MessageKey, args?: Record<string, MessageArg>): string {
  return text(LANGUAGE, key, args)
}

/** The text of a message from the presentation (`{key, args}` on the wire); empty for none. */
export function tm(message: Message | WireMessage | null | undefined): string {
  return message ? translate(LANGUAGE, message as Message) : ""
}

export type { Message, MessageArg, MessageKey }
